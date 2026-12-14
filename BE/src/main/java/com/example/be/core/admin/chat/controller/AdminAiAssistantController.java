package com.example.be.core.admin.chat.controller;

import com.example.be.core.admin.chat.service.AdminAiAssistantService;
import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(RoutesConstant.ADMIN_AI_ASSISTANT)
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminAiAssistantController {

    private final AdminAiAssistantService adminAiAssistantService;

    @GetMapping("/summary/{id}")
    public ResponseEntity<ApiResponse<String>> summarizeChat(@PathVariable String id) {
        log.info("Admin AI Assistant requested summary for chat: {}", id);
        return ResponseEntity.ok(ApiResponse.success(adminAiAssistantService.summarizeChat(id), "Lấy tóm tắt thành công"));
    }

    @GetMapping("/dashboard-insights")
    public ResponseEntity<ApiResponse<String>> getDashboardInsights() {
        log.info("Admin AI Assistant requested dashboard insights");
        return ResponseEntity.ok(ApiResponse.success(adminAiAssistantService.getDashboardInsights(), "Lấy phân tích thành công"));
    }
}
