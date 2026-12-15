package com.example.be.infrastructure.security;

import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.SecurityConstants;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.security.exception.CustomAccessDeniedHandler;
import com.example.be.infrastructure.security.exception.CustomAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import java.util.HashMap;
import java.util.Map;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@RequiredArgsConstructor
@EnableMethodSecurity(securedEnabled = true, jsr250Enabled = true)
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomAccessDeniedHandler customAccessDeniedHandler;
    private final CustomAuthenticationEntryPoint customAuthenticationEntryPoint;

    @Value("${allowed.origin}")
    public String ALLOWED_ORIGIN;

    @Value("${app.security.expose-swagger:false}")
    private boolean exposeSwagger;

    @Value("${app.security.prometheus-token:}")
    private String prometheusScrapeToken;

    @Bean
    public PasswordEncoder passwordEncoder() {
        String idForEncode = "bcrypt";
        Map<String, PasswordEncoder> encoders = new HashMap<>();
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(10);
        encoders.put(idForEncode, bcrypt);

        DelegatingPasswordEncoder delegatingPasswordEncoder = new DelegatingPasswordEncoder(idForEncode, encoders);
        // Quan trọng: Nếu không tìm thấy {id}, mặc định dùng BCrypt để so khớp
        delegatingPasswordEncoder.setDefaultPasswordEncoderForMatches(bcrypt);

        return delegatingPasswordEncoder;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        // Ngăn dò tài khoản tồn tại (User Enumeration): luôn gộp thành BadCredentialsException
        authProvider.setHideUserNotFoundExceptions(true);
        return authProvider;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();

        if (org.springframework.util.StringUtils.hasText(ALLOWED_ORIGIN)) {
            Arrays.stream(ALLOWED_ORIGIN.split(","))
                    .map(String::trim)
                    .filter(origin -> !origin.isEmpty())
                    .forEach(config::addAllowedOriginPattern);
        }

        // Always allow production domains, AeroStride Render deployments, and local dev
        config.addAllowedOriginPattern("https://*.aerostride.me");
        config.addAllowedOriginPattern("https://aerostride.me");
        config.addAllowedOriginPattern("https://aerostride*.onrender.com");
        config.addAllowedOriginPattern("http://localhost:*");
        config.addAllowedOriginPattern("http://127.0.0.1:*");

        config.setAllowedHeaders(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        config.setExposedHeaders(List.of("Authorization", "Content-Disposition", "X-Total-Count"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L); // Cache preflight CORS response for 1 hour to reduce server load

        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.cors(c -> c.configurationSource(corsConfigurationSource()));

        // CSRF protection is disabled for this REST API as we use stateless JWT authentication.
        // This is safe because JWTs are passed in headers, not automatically by the browser in cookies.
        http.csrf(csrf -> csrf.disable());
        http.formLogin(AbstractHttpConfigurer::disable);
        http.httpBasic(AbstractHttpConfigurer::disable);
        http.sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.headers(headers -> headers
                .contentTypeOptions(org.springframework.security.config.Customizer.withDefaults())
                .frameOptions(frame -> frame.deny())
                .referrerPolicy(ref -> ref.policy(
                        org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .addHeaderWriter(new org.springframework.security.web.header.writers.StaticHeadersWriter(
                        "Permissions-Policy", "geolocation=(), microphone=(), camera=()")));

        http.exceptionHandling(e -> {
            e.accessDeniedHandler(customAccessDeniedHandler);
            e.authenticationEntryPoint(customAuthenticationEntryPoint);
        });

        // Add JWT filter
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        http.authorizeHttpRequests(auth -> auth
                // Allow all OPTIONS requests (CORS preflight)
                .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()

                // Allow public GET for product reviews
                .requestMatchers(org.springframework.http.HttpMethod.GET, RoutesConstant.CUSTOMER_REVIEW + "/product/**").permitAll()

                // Restrict media listing, upload, and delete to ADMIN/STAFF while serving individual assets publicly
                .requestMatchers(org.springframework.http.HttpMethod.GET, RoutesConstant.MEDIA, RoutesConstant.MEDIA + "/").hasAnyRole(VaiTro.STAFF, VaiTro.ADMIN)
                .requestMatchers(org.springframework.http.HttpMethod.GET, RoutesConstant.MEDIA + "/*").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.POST, RoutesConstant.MEDIA + "/upload").hasAnyRole(VaiTro.STAFF, VaiTro.ADMIN)
                .requestMatchers(org.springframework.http.HttpMethod.DELETE, RoutesConstant.MEDIA + "/*").hasAnyRole(VaiTro.STAFF, VaiTro.ADMIN)

                // Allow public VNPay callback, mobile bridge, server-to-server IPN & guest payment URL creation (confirm-order requires ADMIN/STAFF)
                .requestMatchers(org.springframework.http.HttpMethod.GET, RoutesConstant.PAYMENT + "/vnpay-callback").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET, RoutesConstant.PAYMENT + "/vnpay-mobile-callback").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET, RoutesConstant.PAYMENT + "/vnpay-ipn").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.POST, RoutesConstant.PAYMENT + "/create").permitAll()
                .requestMatchers(RoutesConstant.PAYMENT + "/confirm-order/**").hasAnyRole(VaiTro.STAFF, VaiTro.ADMIN)

                // Restrict Swagger/OpenAPI to ADMIN unless explicitly exposed via app.security.expose-swagger=true
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
                .access((authentication, context) -> new org.springframework.security.authorization.AuthorizationDecision(
                        exposeSwagger || (authentication.get() != null && authentication.get().getAuthorities().stream()
                                .anyMatch(a -> ("ROLE_" + VaiTro.ADMIN).equals(a.getAuthority())))))

                // Public endpoints
                .requestMatchers(SecurityConstants.PUBLIC_URLS).permitAll()

                // Allow Prometheus scrape via dedicated Bearer token or authenticated ADMIN
                .requestMatchers("/actuator/prometheus")
                .access((authentication, context) -> new org.springframework.security.authorization.AuthorizationDecision(
                        isPrometheusScrapeAuthorized(authentication.get(), context.getRequest())))

                // Restrict remaining actuator endpoints to ADMIN
                .requestMatchers("/actuator/**").hasRole(VaiTro.ADMIN)

                // Modular route configurations (ordered before general authenticated prefix)
                .requestMatchers(RoutesConstant.STAFF + "/**").hasAnyRole(VaiTro.STAFF, VaiTro.ADMIN)
                .requestMatchers(RoutesConstant.ADMIN + "/**").hasAnyRole(VaiTro.STAFF, VaiTro.ADMIN)
                .requestMatchers(RoutesConstant.CUSTOMER + "/**").hasRole(VaiTro.CUSTOMER)

                // General authenticated prefix
                .requestMatchers(RoutesConstant.API_PREFIX + "/**").authenticated()

                // Deny all other requests
                .anyRequest().denyAll());

        return http.build();
    }

    private boolean isPrometheusScrapeAuthorized(
            org.springframework.security.core.Authentication auth,
            jakarta.servlet.http.HttpServletRequest request
    ) {
        if (auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + VaiTro.ADMIN).equals(a.getAuthority()))) {
            return true;
        }
        if (prometheusScrapeToken == null || prometheusScrapeToken.isBlank() || request == null) {
            return false;
        }
        String header = request.getHeader(SecurityConstants.JWT_HEADER);
        if (header == null || !header.startsWith(SecurityConstants.JWT_PREFIX)) {
            return false;
        }
        String provided = header.substring(SecurityConstants.JWT_PREFIX.length()).trim();
        return java.security.MessageDigest.isEqual(
                prometheusScrapeToken.trim().getBytes(java.nio.charset.StandardCharsets.UTF_8),
                provided.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

}
