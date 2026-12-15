package com.example.be.infrastructure.config;

import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Flyway configuration to handle migration strategies.
 * In dev/local environments with Hibernate ddl-auto=update, defer Flyway until Hibernate finishes.
 * In prod/ci-mysql environments (ddl-auto=validate), standard Flyway runs BEFORE Hibernate.
 */
@Configuration
@Profile("!prod & !ci-mysql")
public class FlywayConfig {

    // Chặn Flyway chạy mặc định trước Hibernate
    @Bean
    public FlywayMigrationStrategy flywayMigrationStrategy() {
        return flyway -> {
            // Không làm gì ở đây để defer quá trình migrate cho đến khi Hibernate tạo xong bảng
        };
    }

    // Chạy Flyway sau khi toàn bộ ứng dụng (bao gồm Hibernate tạo bảng) đã khởi động xong
    @org.springframework.context.event.EventListener(org.springframework.boot.context.event.ApplicationReadyEvent.class)
    public void runFlyway(org.springframework.boot.context.event.ApplicationReadyEvent event) {
        try {
            org.flywaydb.core.Flyway flyway = event.getApplicationContext().getBean(org.flywaydb.core.Flyway.class);
            flyway.repair();
            flyway.migrate();
        } catch (org.springframework.beans.factory.NoSuchBeanDefinitionException e) {
            // Flyway is disabled, skip migration
        }
    }
}
