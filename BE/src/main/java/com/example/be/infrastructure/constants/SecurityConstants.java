package com.example.be.infrastructure.constants;

public final class SecurityConstants {
    private SecurityConstants() {}

    public static final String JWT_HEADER = "Authorization";
    public static final String JWT_PREFIX = "Bearer ";

    public static final String[] PUBLIC_URLS = {
        RoutesConstant.AUTH + "/**",
        RoutesConstant.CUSTOMER_LANDING + "/**",
        RoutesConstant.CUSTOMER_SAN_PHAM + "/**",
        RoutesConstant.CUSTOMER_CART + "/**",
        "/uploads/**",
        "/swagger-ui/**",
        "/v3/api-docs/**",
        "/ws/**",
        "/ws-chat/**",
        RoutesConstant.CUSTOMER_CHAT + "/**",
        RoutesConstant.CUSTOMER_PHIEU_GIAM_GIA + "/**",
        RoutesConstant.CUSTOMER_ORDER + "/checkout",
        RoutesConstant.CUSTOMER_ORDER + "/track",
        RoutesConstant.CUSTOMER_ORDER + "/vouchers",
        RoutesConstant.CUSTOMER_LIEN_HE + "/**",
        RoutesConstant.CUSTOMER_TIN_TUC + "/**",
        RoutesConstant.CUSTOMER_GIOI_THIEU + "/**",
        RoutesConstant.CUSTOMER_BACK_IN_STOCK + "/**",
        RoutesConstant.CUSTOMER_CMS + "/**",
        RoutesConstant.CUSTOMER_SITEMAP + "/**",
        RoutesConstant.CONFIG + "/**",
        RoutesConstant.COMMON_GHN + "/**",
        RoutesConstant.CRON + "/ping",
        RoutesConstant.CRON + "/ping-db",
        "/actuator/health",
        "/actuator/info",
        "/actuator/prometheus",
        "/",
        "/error"
    };
}
