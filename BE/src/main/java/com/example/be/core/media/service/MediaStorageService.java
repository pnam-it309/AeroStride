package com.example.be.core.media.service;

import com.example.be.core.media.dto.MediaUploadResponse;
import com.example.be.entity.MediaAsset;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

public interface MediaStorageService {

    MediaUploadResponse store(MultipartFile file, String uploadedBy);

    Optional<MediaAsset> findById(String id);

    void deleteById(String id);
}
