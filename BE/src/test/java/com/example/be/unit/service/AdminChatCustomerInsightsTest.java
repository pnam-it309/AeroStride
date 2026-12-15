package com.example.be.unit.service;

import com.example.be.core.admin.chat.repository.AdminCuocHoiThoaiRepository;
import com.example.be.core.admin.chat.repository.AdminTinNhanRepository;
import com.example.be.core.admin.chat.service.AiChatService;
import com.example.be.core.admin.chat.service.impl.AdminChatServiceImpl;
import com.example.be.entity.CuocHoiThoai;
import com.example.be.entity.DiaChi;
import com.example.be.entity.HoaDon;
import com.example.be.entity.KhachHang;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.security.service.UserPresenceService;
import com.example.be.repository.HoaDonRepository;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.NhanVienRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminChatCustomerInsightsTest {

    @Mock private AdminCuocHoiThoaiRepository conversationRepository;
    @Mock private AdminTinNhanRepository messageRepository;
    @Mock private NhanVienRepository nhanVienRepository;
    @Mock private KhachHangRepository khachHangRepository;
    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private AiChatService aiChatService;
    @Mock private UserPresenceService userPresenceService;
    @Mock private HoaDonRepository hoaDonRepository;

    @InjectMocks
    private AdminChatServiceImpl service;

    @Test
    @SuppressWarnings("unchecked")
    void getCustomerInsightsAndUpdateNote_usesRealDatabaseEntitiesWithoutFabrication() {
        ReflectionTestUtils.setField(service, "hoaDonRepository", hoaDonRepository);

        DiaChi addr = DiaChi.builder()
                .diaChiChiTiet("21A Le Duc Tho")
                .phuongXa("My Dinh 2")
                .thanhPho("Nam Tu Liem")
                .tinh("Ha Noi")
                .build();
        KhachHang kh = new KhachHang();
        kh.setId("kh-1");
        kh.setTen("Nguyen Van A");
        kh.setEmail("nva@example.com");
        kh.setSdt("0901234567");
        kh.setDiaChi(addr);
        kh.setGhiChu("Khach VIP");
        kh.setNgayTao(1700000000000L);

        CuocHoiThoai conv = CuocHoiThoai.builder().khachHang(kh).build();
        conv.setId("conv-1");

        HoaDon hdDone = HoaDon.builder()
                .maHoaDon("HD-100")
                .trangThai(OrderStatus.HOAN_THANH)
                .tongTienSauGiam(new BigDecimal("1500000"))
                .build();
        hdDone.setId("hd-100");
        hdDone.setNgayTao(1710000000000L);

        HoaDon hdCancelled = HoaDon.builder()
                .maHoaDon("HD-099")
                .trangThai(OrderStatus.DA_HUY)
                .tongTienSauGiam(new BigDecimal("900000"))
                .build();
        hdCancelled.setId("hd-099");

        when(conversationRepository.findById("conv-1")).thenReturn(Optional.of(conv));
        when(hoaDonRepository.findByKhachHangIdOrderByNgayTaoDesc("kh-1")).thenReturn(List.of(hdDone, hdCancelled));

        Map<String, Object> insights = service.getCustomerInsights("conv-1");
        assertEquals(true, insights.get("linkedCustomer"));
        assertEquals("nva@example.com", insights.get("email"));
        assertEquals("0901234567", insights.get("phone"));
        assertEquals("21A Le Duc Tho, My Dinh 2, Nam Tu Liem, Ha Noi", insights.get("address"));
        assertEquals("Khach VIP", insights.get("note"));

        Map<String, Object> overview = (Map<String, Object>) insights.get("purchaseOverview");
        assertEquals(2, overview.get("totalOrders"));
        assertEquals(new BigDecimal("1500000"), overview.get("totalSpend"));

        Map<String, Object> recent = (Map<String, Object>) insights.get("recentOrder");
        assertEquals("HD-100", recent.get("code"));

        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(inv -> inv.getArgument(0));
        Map<String, Object> updatedNote = service.updateCustomerNote("conv-1", "Ghi chu moi");
        assertEquals("Ghi chu moi", updatedNote.get("note"));
        assertEquals("Ghi chu moi", kh.getGhiChu());

        // Anonymous guest chat has linkedCustomer = false and does not fabricate email/orders
        CuocHoiThoai guestConv = CuocHoiThoai.builder().maPhien("guest_9999").build();
        guestConv.setId("conv-guest");
        when(conversationRepository.findById("conv-guest")).thenReturn(Optional.of(guestConv));

        Map<String, Object> guestInsights = service.getCustomerInsights("conv-guest");
        assertEquals(false, guestInsights.get("linkedCustomer"));
        assertNull(guestInsights.get("email"));
        assertNull(guestInsights.get("recentOrder"));
    }
}
