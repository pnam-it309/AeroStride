package com.example.be.core.common.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.jobs.KeepAliveJob;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.CRON)
@RequiredArgsConstructor
public class CronController {

    private final KeepAliveJob keepAliveJob;

    /**
     * Endpoint công khai cho phép dịch vụ cron bên ngoài (hoặc curl) gọi vào để trigger job hoặc ping backend + DB.
     * Hỗ trợ cả GET và POST tại: /api/v1/cron/ping
     */
    @GetMapping("/ping")
    public ResponseEntity<ApiResponse<Map<String, Object>>> pingGet() {
        return handlePing();
    }

    @PostMapping("/ping")
    public ResponseEntity<ApiResponse<Map<String, Object>>> pingPost() {
        return handlePing();
    }

    /**
     * Endpoint công khai chuyên dùng để ping trực tiếp tới Database (Aiven MySQL) bằng SELECT 1.
     * Trả về 200 OK nếu DB hoạt động, 503 Service Unavailable nếu DB mất kết nối.
     * Hỗ trợ cả GET và POST tại: /api/v1/cron/ping-db
     */
    @GetMapping("/ping-db")
    public ResponseEntity<ApiResponse<Map<String, Object>>> pingDbGet() {
        return handlePingDb();
    }

    @PostMapping("/ping-db")
    public ResponseEntity<ApiResponse<Map<String, Object>>> pingDbPost() {
        return handlePingDb();
    }

    private ResponseEntity<ApiResponse<Map<String, Object>>> handlePing() {
        KeepAliveJob.DbPingResult dbResult = keepAliveJob.pingDatabase();
        Map<String, Object> result = new HashMap<>();
        result.put("status", "UP");
        result.put("dbStatus", dbResult.up() ? "UP" : "DOWN");
        result.put("dbLatencyMs", dbResult.latencyMs());
        result.put("executedAt", LocalDateTime.now().toString());
        if (!dbResult.up() && dbResult.error() != null) {
            result.put("dbError", dbResult.error());
        }
        return ResponseEntity.ok(ApiResponse.success(result, "Trigger cronjob thành công"));
    }

    private ResponseEntity<ApiResponse<Map<String, Object>>> handlePingDb() {
        KeepAliveJob.DbPingResult dbResult = keepAliveJob.pingDatabase();
        Map<String, Object> result = new HashMap<>();
        result.put("dbStatus", dbResult.up() ? "UP" : "DOWN");
        result.put("latencyMs", dbResult.latencyMs());
        result.put("checkedAt", dbResult.checkedAt().toString());
        if (dbResult.up()) {
            return ResponseEntity.ok(ApiResponse.success(result, "Database đang hoạt động bình thường"));
        }
        result.put("error", dbResult.error());
        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .success(false)
                .status(HttpStatus.SERVICE_UNAVAILABLE.value())
                .code("DB_UNAVAILABLE")
                .message("Không thể kết nối tới Database")
                .data(result)
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }
}
