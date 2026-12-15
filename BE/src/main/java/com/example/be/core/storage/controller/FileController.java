package com.example.be.core.storage.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.media.dto.MediaUploadResponse;
import com.example.be.core.media.service.MediaStorageService;
import com.example.be.core.storage.StorageService;
import com.example.be.core.storage.dto.FileUploadResult;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Storage controller synchronized with self-hosted database MediaStorageService (/api/v1/media).
 * Retains /api/v1/storage/** routes for backward compatibility with existing clients.
 */
@RestController
@RequestMapping(RoutesConstant.STORAGE)
@PreAuthorize("isAuthenticated()")
@Slf4j
public class FileController {

    private final StorageService storageService;
    private final MediaStorageService mediaStorageService;

    @Autowired
    public FileController(
            StorageService storageService,
            @Autowired(required = false) MediaStorageService mediaStorageService
    ) {
        this.storageService = storageService;
        this.mediaStorageService = mediaStorageService;
    }

    public FileController(StorageService storageService) {
        this(storageService, null);
    }

    @GetMapping("/files")
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
    public ResponseEntity<ApiResponse<Object>> listFiles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        if (mediaStorageService == null) {
            return ResponseEntity.ok(ApiResponse.success(java.util.Collections.emptyList()));
        }
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        return ResponseEntity.ok(ApiResponse.success(mediaStorageService.list(PageRequest.of(safePage, safeSize))));
    }

    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<FileUploadResult>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "aerostride/general") String folder,
            Authentication authentication) {
        if (mediaStorageService != null) {
            String actor = (authentication != null && authentication.isAuthenticated())
                    ? authentication.getName()
                    : "SYSTEM";
            MediaUploadResponse uploaded = mediaStorageService.store(file, actor);
            String ct = uploaded.getContentType();
            String format = (ct != null && ct.contains("/")) ? ct.substring(ct.indexOf('/') + 1) : null;
            return ResponseEntity.ok(ApiResponse.success(FileUploadResult.builder()
                    .fileUrl(uploaded.getUrl())
                    .publicId(uploaded.getId())
                    .format(format)
                    .build()));
        }
        return ResponseEntity.ok(ApiResponse.success(storageService.uploadFile(file, folder)));
    }

    @DeleteMapping("/files/{publicId}")
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
    public ResponseEntity<ApiResponse<Void>> deleteFile(@PathVariable String publicId) {
        if (mediaStorageService != null) {
            mediaStorageService.deleteById(publicId);
            return ResponseEntity.ok(ApiResponse.success(null));
        }
        storageService.deleteFile(publicId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
