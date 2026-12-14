package com.example.be.core.common.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.jobs.KeepAliveJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping(RoutesConstant.CRON)
@RequiredArgsConstructor
public class CronController {

    private final KeepAliveJob keepAliveJob;

    @GetMapping("/ping")
    public ResponseEntity<ApiResponse<Map<String, Object>>> pingGet() {
        return handlePing();
    }

    @PostMapping("/ping")
    public ResponseEntity<ApiResponse<Map<String, Object>>> pingPost() {
        return handlePing();
    }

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
        if (!dbResult.up()) {
            log.warn("Cron ping detected database connectivity failure: {}", dbResult.error());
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
        log.warn("Cron ping-db failed: {}", dbResult.error());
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
