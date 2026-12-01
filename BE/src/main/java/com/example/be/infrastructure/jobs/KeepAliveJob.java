package com.example.be.infrastructure.jobs;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * KeepAliveJob
 * Cron Job tự động chạy định kỳ 14 phút 1 lần để giữ backend & Aiven MySQL luôn hoạt động.
 * Cú pháp cron "0 *&#47;14 * * * *" đảm bảo job KHÔNG chạy khi ứng dụng vừa khởi động (startup),
 * mà chỉ chạy đúng vào các thời điểm phút 0, 14, 28, 42, 56 của mỗi giờ.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KeepAliveJob {

    private static final String PING_QUERY = "SELECT 1";

    private final JdbcTemplate jdbcTemplate;

    public record DbPingResult(boolean up, long latencyMs, LocalDateTime checkedAt, String error) {}

    /**
     * Ping trực tiếp tới database (Aiven MySQL) bằng truy vấn nhẹ SELECT 1
     * để giữ kết nối sống và đánh thức DB nếu đang ở trạng thái nghỉ.
     */
    public DbPingResult pingDatabase() {
        long startNanos = System.nanoTime();
        LocalDateTime now = LocalDateTime.now();
        try {
            Integer result = jdbcTemplate.queryForObject(PING_QUERY, Integer.class);
            long latencyMs = (System.nanoTime() - startNanos) / 1_000_000L;
            boolean ok = result != null && result == 1;
            if (ok) {
                log.info("DB Ping [KeepAliveJob] - Aiven MySQL UP ({} ms) lúc: {}", latencyMs, now);
                return new DbPingResult(true, latencyMs, now, null);
            }
            String err = "Unexpected SELECT 1 result: " + result;
            log.warn("DB Ping [KeepAliveJob] - {}", err);
            return new DbPingResult(false, latencyMs, now, err);
        } catch (Exception ex) {
            long latencyMs = (System.nanoTime() - startNanos) / 1_000_000L;
            log.error("DB Ping [KeepAliveJob] - Không thể kết nối DB sau {} ms: {}", latencyMs, ex.getMessage());
            return new DbPingResult(false, latencyMs, now, ex.getMessage());
        }
    }

    @Scheduled(cron = "0 */14 * * * *")
    public void execute() {
        DbPingResult dbResult = pingDatabase();
        log.info(
                "Cron Job [KeepAliveJob] - Heartbeat định kỳ 14 phút hoàn tất (DB={}, {} ms) lúc: {}",
                dbResult.up() ? "UP" : "DOWN",
                dbResult.latencyMs(),
                dbResult.checkedAt()
        );
    }
}
