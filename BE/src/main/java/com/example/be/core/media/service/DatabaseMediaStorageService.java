package com.example.be.core.media.service;

import com.example.be.core.media.dto.MediaAssetSummaryResponse;
import com.example.be.core.media.dto.MediaUploadResponse;
import com.example.be.core.media.repository.MediaAssetRepository;
import com.example.be.entity.MediaAsset;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.exceptions.StorageProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Zero-external-dependency database media storage backed by `media_asset` with SHA-256 deduplication.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DatabaseMediaStorageService implements MediaStorageService {

    private final ImageSecurityValidator securityValidator;
    private final ImageSanitizerProcessor sanitizerProcessor;
    private final MediaAssetRepository mediaAssetRepository;

    @Override
    @Transactional
    public MediaUploadResponse store(MultipartFile file, String uploadedBy) {
        ImageSecurityValidator.ValidatedImage validated = securityValidator.validate(file);
        ImageSanitizerProcessor.SanitizedImage sanitized = sanitizerProcessor.sanitize(validated);

        String sha256 = sha256Hex(sanitized.bytes());
        Optional<MediaAsset> existing = mediaAssetRepository.findBySha256(sha256);
        if (existing.isPresent()) {
            log.debug("Deduplicated media upload sha256={} -> existing id={}", sha256, existing.get().getId());
            return toResponse(existing.get(), true);
        }

        String etag = "\"" + sha256.substring(0, 16) + "\"";
        MediaAsset asset = MediaAsset.builder()
                .sha256(sha256)
                .contentType(sanitized.contentType())
                .sizeBytes((long) sanitized.bytes().length)
                .etag(etag)
                .width(sanitized.width())
                .height(sanitized.height())
                .originalFilename(validated.sanitizedFilename())
                .data(sanitized.bytes())
                .createdBy(uploadedBy)
                .createdAt(System.currentTimeMillis())
                .build();

        try {
            MediaAsset saved = mediaAssetRepository.save(asset);
            return toResponse(saved, false);
        } catch (DataIntegrityViolationException e) {
            Optional<MediaAsset> concurrent = mediaAssetRepository.findBySha256(sha256);
            if (concurrent.isPresent()) {
                log.debug("Concurrent media upload deduplicated sha256={} -> id={}", sha256, concurrent.get().getId());
                return toResponse(concurrent.get(), true);
            }
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MediaAssetSummaryResponse> list(Pageable pageable) {
        return mediaAssetRepository.findAllSummaries(pageable)
                .map(this::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MediaAsset> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return mediaAssetRepository.findById(id);
    }

    @Override
    @Transactional
    public void deleteById(String id) {
        if (id == null || id.isBlank()) {
            return;
        }
        mediaAssetRepository.deleteById(id);
    }

    private MediaAssetSummaryResponse toSummaryResponse(MediaAssetRepository.MediaAssetSummaryProjection p) {
        return MediaAssetSummaryResponse.builder()
                .id(p.getId())
                .url(RoutesConstant.MEDIA + "/" + p.getId())
                .originalFilename(p.getOriginalFilename())
                .contentType(p.getContentType())
                .sizeBytes(p.getSizeBytes() != null ? p.getSizeBytes() : 0L)
                .etag(p.getEtag())
                .sha256(p.getSha256())
                .width(p.getWidth())
                .height(p.getHeight())
                .createdBy(p.getCreatedBy())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private MediaUploadResponse toResponse(MediaAsset asset, boolean deduplicated) {
        return MediaUploadResponse.builder()
                .id(asset.getId())
                .url(RoutesConstant.MEDIA + "/" + asset.getId())
                .contentType(asset.getContentType())
                .sizeBytes(asset.getSizeBytes())
                .etag(asset.getEtag())
                .sha256(asset.getSha256())
                .width(asset.getWidth())
                .height(asset.getHeight())
                .deduplicated(deduplicated)
                .build();
    }

    private String sha256Hex(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new StorageProcessingException("SHA-256 algorithm unavailable", e);
        }
    }
}
