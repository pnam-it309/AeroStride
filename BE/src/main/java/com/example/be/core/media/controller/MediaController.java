package com.example.be.core.media.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.media.dto.MediaAssetSummaryResponse;
import com.example.be.core.media.dto.MediaUploadResponse;
import com.example.be.core.media.service.MediaStorageService;
import com.example.be.entity.MediaAsset;
import com.example.be.infrastructure.config.ratelimit.RateLimit;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping(RoutesConstant.MEDIA)
@RequiredArgsConstructor
public class MediaController {

    private static final String IMMUTABLE_CACHE_CONTROL = CacheControl.maxAge(365, TimeUnit.DAYS)
            .cachePublic()
            .immutable()
            .getHeaderValue();
    private static final String SANDBOX_CSP = "default-src 'none'; sandbox";

    private final MediaStorageService mediaStorageService;

    @GetMapping
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
    public ResponseEntity<ApiResponse<Page<MediaAssetSummaryResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Page<MediaAssetSummaryResponse> result = mediaStorageService.list(PageRequest.of(safePage, safeSize));
        return ResponseEntity.ok(ApiResponse.success(result, "Media assets retrieved successfully"));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
    @RateLimit(limit = 30, windowSeconds = 60)
    public ResponseEntity<ApiResponse<MediaUploadResponse>> upload(
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {
        String actor = (authentication != null && authentication.isAuthenticated())
                ? authentication.getName()
                : "SYSTEM";
        MediaUploadResponse response = mediaStorageService.store(file, actor);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Media uploaded successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        mediaStorageService.deleteById(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Media deleted successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> serve(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch
    ) {
        Optional<MediaAsset> optional = mediaStorageService.findById(id);
        if (optional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        MediaAsset asset = optional.get();
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CACHE_CONTROL, IMMUTABLE_CACHE_CONTROL);
        headers.setETag(asset.getEtag());
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Content-Security-Policy", SANDBOX_CSP);

        if (ifNoneMatch != null && etagMatches(ifNoneMatch, asset.getEtag())) {
            return new ResponseEntity<>(null, headers, HttpStatus.NOT_MODIFIED);
        }

        headers.setContentType(MediaType.parseMediaType(asset.getContentType()));
        headers.setContentLength(asset.getSizeBytes());
        return new ResponseEntity<>(asset.getData(), headers, HttpStatus.OK);
    }

    private boolean etagMatches(String ifNoneMatchHeader, String currentEtag) {
        String normalizedCurrent = stripWeakPrefix(currentEtag.trim());
        for (String candidate : ifNoneMatchHeader.split(",")) {
            String trimmed = candidate.trim();
            if ("*".equals(trimmed) || normalizedCurrent.equals(stripWeakPrefix(trimmed))) {
                return true;
            }
        }
        return false;
    }

    private String stripWeakPrefix(String etag) {
        return etag.startsWith("W/") ? etag.substring(2).trim() : etag;
    }
}
