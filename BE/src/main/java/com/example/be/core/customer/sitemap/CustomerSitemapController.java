package com.example.be.core.customer.sitemap;

import com.example.be.infrastructure.constants.RoutesConstant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER_SITEMAP)
@RequiredArgsConstructor
public class CustomerSitemapController {

    private final CustomerSitemapService customerSitemapService;

    @Value("${app.public_url}")
    private String publicUrl;

    @GetMapping(value = "/products.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String getProductSitemap() {
        return customerSitemapService.buildProductSitemapXml(publicUrl);
    }
}
