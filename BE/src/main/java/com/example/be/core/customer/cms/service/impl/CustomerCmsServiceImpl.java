package com.example.be.core.customer.cms.service.impl;

import com.example.be.core.customer.cms.service.CustomerCmsService;
import com.example.be.entity.BannerTrangChu;
import com.example.be.repository.BannerTrangChuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerCmsServiceImpl implements CustomerCmsService {

    private final BannerTrangChuRepository bannerRepository;

    @Override
    public List<BannerTrangChu> getActiveBanners() {
        return bannerRepository.findByHienThiTrueOrderByThuTuAscNgayTaoDesc();
    }
}
