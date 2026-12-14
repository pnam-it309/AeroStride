package com.example.be.core.admin.cms.service;

import com.example.be.entity.BaiVietTinTuc;
import com.example.be.entity.BannerTrangChu;

import java.util.List;

public interface AdminCmsService {
    List<BaiVietTinTuc> listNews();
    BaiVietTinTuc createNews(BaiVietTinTuc req);
    BaiVietTinTuc updateNews(String id, BaiVietTinTuc req);
    void deleteNews(String id);

    List<BannerTrangChu> listBanners();
    BannerTrangChu createBanner(BannerTrangChu req);
    BannerTrangChu updateBanner(String id, BannerTrangChu req);
    void deleteBanner(String id);
}
