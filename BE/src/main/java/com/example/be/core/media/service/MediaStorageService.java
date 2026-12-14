package com.example.be.core.media.service;

import com.example.be.core.media.dto.MediaAssetSummaryResponse;
import com.example.be.core.media.dto.MediaUploadResponse;
import com.example.be.entity.MediaAsset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

public interface MediaStorageService {

    MediaUploadResponse store(MultipartFile file, String uploadedBy);

    Page<MediaAssetSummaryResponse> list(Pageable pageable);

    Optional<MediaAsset> findById(String id);

    void deleteById(String id);
}
