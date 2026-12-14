package com.example.be.core.admin.lienhe.service.impl;

import com.example.be.core.admin.lienhe.service.AdminLienHeService;
import com.example.be.entity.LienHe;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.LienHeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminLienHeServiceImpl implements AdminLienHeService {

    private static final Set<String> VALID_STATUSES = Set.of("MOI", "DANG_XU_LY", "DA_PHAN_HOI");

    private final LienHeRepository lienHeRepository;

    @Override
    public List<LienHe> list(String trangThai, String keyword) {
        List<LienHe> list = (trangThai != null && !trangThai.isBlank() && VALID_STATUSES.contains(trangThai))
                ? lienHeRepository.findByTrangThaiXuLyOrderByNgayTaoDesc(trangThai)
                : lienHeRepository.findAllByOrderByNgayTaoDesc();

        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim().toLowerCase();
            list = list.stream()
                    .filter(item -> (item.getTen() != null && item.getTen().toLowerCase().contains(kw))
                            || (item.getEmail() != null && item.getEmail().toLowerCase().contains(kw))
                            || (item.getSdt() != null && item.getSdt().toLowerCase().contains(kw))
                            || (item.getChuDe() != null && item.getChuDe().toLowerCase().contains(kw))
                            || (item.getNoiDung() != null && item.getNoiDung().toLowerCase().contains(kw)))
                    .toList();
        }
        return list;
    }

    @Override
    @Transactional
    public LienHe updateStatus(String id, Map<String, String> body) {
        LienHe entity = lienHeRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy yêu cầu liên hệ.", HttpStatus.NOT_FOUND));
        if (body != null) {
            String newStatus = body.get("trangThai");
            if (newStatus != null && !newStatus.isBlank()) {
                if (!VALID_STATUSES.contains(newStatus)) {
                    throw new BusinessException("Trạng thái không hợp lệ.");
                }
                entity.setTrangThaiXuLy(newStatus);
            }
            if (body.containsKey("ghiChuAdmin")) {
                entity.setGhiChuAdmin(body.get("ghiChuAdmin"));
            }
        }
        return lienHeRepository.save(entity);
    }

    @Override
    @Transactional
    public void delete(String id) {
        if (!lienHeRepository.existsById(id)) {
            throw new BusinessException("Không tìm thấy yêu cầu liên hệ.", HttpStatus.NOT_FOUND);
        }
        lienHeRepository.deleteById(id);
    }
}
