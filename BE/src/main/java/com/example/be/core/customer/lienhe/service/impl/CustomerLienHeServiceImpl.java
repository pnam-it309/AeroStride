package com.example.be.core.customer.lienhe.service.impl;

import com.example.be.core.customer.lienhe.model.request.CustomerLienHeRequest;
import com.example.be.core.customer.lienhe.service.CustomerLienHeService;
import com.example.be.entity.LienHe;
import com.example.be.repository.LienHeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerLienHeServiceImpl implements CustomerLienHeService {

    private final LienHeRepository lienHeRepository;

    @Override
    @Transactional
    public LienHe submitContact(CustomerLienHeRequest request) {
        LienHe entity = LienHe.builder()
                .ten(request.getTen())
                .sdt(request.getSdt())
                .email(request.getEmail())
                .chuDe(request.getChuDe())
                .noiDung(request.getNoiDung())
                .trangThaiXuLy("MOI")
                .build();
        return lienHeRepository.save(entity);
    }
}
