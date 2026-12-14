package com.example.be.core.admin.chat.service.impl;

import com.example.be.core.admin.chat.service.AdminAiAssistantService;
import com.example.be.core.admin.chat.service.AiChatService;
import com.example.be.core.admin.hoadon.repository.AdminHoaDonRepository;
import com.example.be.entity.CuocHoiThoai;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.CuocHoiThoaiRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminAiAssistantServiceImpl implements AdminAiAssistantService {

    private final AiChatService aiChatService;
    private final CuocHoiThoaiRepository cuocHoiThoaiRepository;
    private final AdminHoaDonRepository adminHoaDonRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;

    @Override
    public String summarizeChat(String chatId) {
        CuocHoiThoai chat = cuocHoiThoaiRepository.findById(chatId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy cuộc hội thoại", HttpStatus.NOT_FOUND));
        return aiChatService.summarizeChat(chat);
    }

    @Override
    public String getDashboardInsights() {
        long pendingOrders = adminHoaDonRepository.countByTrangThai(OrderStatus.CHO_XAC_NHAN);
        long lowStockItems = chiTietSanPhamRepository.countBySoLuongLessThan(5);
        return aiChatService.getDashboardInsights((int) pendingOrders, (int) lowStockItems);
    }
}
