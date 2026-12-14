package com.example.be.unit.service;

import com.example.be.core.customer.profile.model.request.CustomerAddressRequest;
import com.example.be.core.customer.profile.model.request.CustomerChangePasswordRequest;
import com.example.be.core.customer.profile.model.response.CustomerProfileResponse;
import com.example.be.core.customer.profile.service.impl.CustomerProfileServiceImpl;
import com.example.be.entity.DiaChi;
import com.example.be.entity.KhachHang;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.DiaChiRepository;
import com.example.be.repository.KhachHangRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerProfileServiceImplTest {

    @Mock private KhachHangRepository khachHangRepository;
    @Mock private DiaChiRepository diaChiRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CustomerProfileServiceImpl service;

    private KhachHang kh;
    private DiaChi addr;

    @BeforeEach
    void setUp() {
        kh = new KhachHang();
        kh.setId("kh-1");
        kh.setTenTaiKhoan("user1");
        kh.setTen("Nguyen Van A");
        kh.setSdt("0912345678");
        kh.setEmail("a@test.com");
        kh.setMatKhau("hashed");

        addr = DiaChi.builder()
                .khachHang(kh)
                .tenNguoiNhan("Nguyen Van A")
                .sdtNguoiNhan("0912345678")
                .tinh("Ha Noi")
                .laMacDinh(true)
                .build();
        addr.setId("dc-1");
    }

    @Test
    void getMyProfile_returnsDefaultAddressFields() {
        when(khachHangRepository.findByTenTaiKhoan("user1")).thenReturn(Optional.of(kh));
        when(diaChiRepository.findByKhachHangId("kh-1")).thenReturn(List.of(addr));

        CustomerProfileResponse res = service.getMyProfile("user1");
        assertEquals("Ha Noi", res.getTinhThanh());
        assertEquals("a@test.com", res.getEmail());
    }

    @Test
    void changePassword_validatesOldPasswordAndMismatch() {
        when(khachHangRepository.findByTenTaiKhoan("user1")).thenReturn(Optional.of(kh));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        CustomerChangePasswordRequest req = new CustomerChangePasswordRequest();
        req.setMatKhauCu("wrong");
        req.setMatKhauMoi("newPass123");
        req.setXacNhanMatKhau("newPass123");

        assertThrows(BusinessException.class, () -> service.changePassword("user1", req));

        req.setMatKhauCu("correct");
        when(passwordEncoder.matches("correct", "hashed")).thenReturn(true);
        when(passwordEncoder.encode("newPass123")).thenReturn("encodedNew");
        service.changePassword("user1", req);

        assertEquals("encodedNew", kh.getMatKhau());
        verify(khachHangRepository).save(kh);
    }

    @Test
    void updateAddress_blocksOtherCustomersAddress() {
        KhachHang other = new KhachHang();
        other.setId("kh-other");
        DiaChi otherAddr = DiaChi.builder().khachHang(other).build();
        otherAddr.setId("dc-other");

        when(khachHangRepository.findByTenTaiKhoan("user1")).thenReturn(Optional.of(kh));
        when(diaChiRepository.findById("dc-other")).thenReturn(Optional.of(otherAddr));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.updateAddress("user1", "dc-other", new CustomerAddressRequest()));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
