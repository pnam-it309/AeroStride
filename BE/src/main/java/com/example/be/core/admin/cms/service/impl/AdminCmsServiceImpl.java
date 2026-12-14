package com.example.be.core.admin.cms.service.impl;

import com.example.be.core.admin.cms.service.AdminCmsService;
import com.example.be.entity.BaiVietTinTuc;
import com.example.be.entity.BannerTrangChu;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.BaiVietTinTucRepository;
import com.example.be.repository.BannerTrangChuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminCmsServiceImpl implements AdminCmsService {

    private final BaiVietTinTucRepository tinTucRepository;
    private final BannerTrangChuRepository bannerRepository;

    @Override
    public List<BaiVietTinTuc> listNews() {
        return tinTucRepository.findAllByOrderByNgayTaoDesc();
    }

    @Override
    @Transactional
    public BaiVietTinTuc createNews(BaiVietTinTuc req) {
        if (req.getTieuDe() == null || req.getTieuDe().isBlank()) {
            throw new BusinessException("Vui lòng nhập tiêu đề bài viết.");
        }
        if (req.getNgayDang() == null || req.getNgayDang().isBlank()) {
            req.setNgayDang(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        }
        if (req.getLuotThich() == null) req.setLuotThich(0);
        if (req.getHienThi() == null) req.setHienThi(true);
        return tinTucRepository.save(req);
    }

    @Override
    @Transactional
    public BaiVietTinTuc updateNews(String id, BaiVietTinTuc req) {
        BaiVietTinTuc entity = tinTucRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy bài viết.", HttpStatus.NOT_FOUND));
        if (req.getTieuDe() != null) entity.setTieuDe(req.getTieuDe());
        if (req.getDanhMuc() != null) entity.setDanhMuc(req.getDanhMuc());
        if (req.getHinhAnh() != null) entity.setHinhAnh(req.getHinhAnh());
        if (req.getNgayDang() != null) entity.setNgayDang(req.getNgayDang());
        if (req.getTacGia() != null) entity.setTacGia(req.getTacGia());
        if (req.getTomTat() != null) entity.setTomTat(req.getTomTat());
        if (req.getNoiDung() != null) entity.setNoiDung(req.getNoiDung());
        if (req.getHienThi() != null) entity.setHienThi(req.getHienThi());
        return tinTucRepository.save(entity);
    }

    @Override
    @Transactional
    public void deleteNews(String id) {
        tinTucRepository.deleteById(id);
    }

    @Override
    public List<BannerTrangChu> listBanners() {
        return bannerRepository.findAllByOrderByThuTuAscNgayTaoDesc();
    }

    @Override
    @Transactional
    public BannerTrangChu createBanner(BannerTrangChu req) {
        if (req.getTieuDe() == null || req.getTieuDe().isBlank()) {
            throw new BusinessException("Vui lòng nhập tiêu đề banner.");
        }
        if (req.getThuTu() == null) req.setThuTu(1);
        if (req.getHienThi() == null) req.setHienThi(true);
        return bannerRepository.save(req);
    }

    @Override
    @Transactional
    public BannerTrangChu updateBanner(String id, BannerTrangChu req) {
        BannerTrangChu entity = bannerRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy banner.", HttpStatus.NOT_FOUND));
        if (req.getTieuDe() != null) entity.setTieuDe(req.getTieuDe());
        if (req.getMoTaNgan() != null) entity.setMoTaNgan(req.getMoTaNgan());
        if (req.getNhanTag() != null) entity.setNhanTag(req.getNhanTag());
        if (req.getHinhAnh() != null) entity.setHinhAnh(req.getHinhAnh());
        if (req.getDuongDanDich() != null) entity.setDuongDanDich(req.getDuongDanDich());
        if (req.getThuTu() != null) entity.setThuTu(req.getThuTu());
        if (req.getHienThi() != null) entity.setHienThi(req.getHienThi());
        return bannerRepository.save(entity);
    }

    @Override
    @Transactional
    public void deleteBanner(String id) {
        bannerRepository.deleteById(id);
    }
}
