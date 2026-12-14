package com.example.be.core.media;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.media.controller.MediaController;
import com.example.be.core.media.dto.MediaAssetSummaryResponse;
import com.example.be.core.media.dto.MediaUploadResponse;
import com.example.be.core.media.repository.MediaAssetRepository;
import com.example.be.core.media.service.DatabaseMediaStorageService;
import com.example.be.core.media.service.ImageSanitizerProcessor;
import com.example.be.core.media.service.ImageSecurityValidator;
import com.example.be.core.media.service.MediaStorageService;
import com.example.be.entity.MediaAsset;
import com.example.be.infrastructure.config.ratelimit.RateLimit;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.StorageProcessingException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MediaStorageAndSecurityTest {

    private final ImageSecurityValidator validator = new ImageSecurityValidator();
    private final ImageSanitizerProcessor sanitizer = new ImageSanitizerProcessor();

    @Mock
    private MediaAssetRepository mediaAssetRepository;

    @Mock
    private MediaStorageService mediaStorageService;

    @Test
    void validator_acceptsValidPngAndRejectsSvgAndHtml() throws Exception {
        byte[] validPng = createPngBytes(300, 200);
        ImageSecurityValidator.ValidatedImage validated = validator.validateBytes(validPng, "shoe.png", "image/png");
        assertEquals(ImageSecurityValidator.ImageFormat.PNG, validated.format());
        assertEquals(300, validated.width());
        assertEquals(200, validated.height());

        byte[] svgPayload = "<svg xmlns=\"http://www.w3.org/2000/svg\" onload=\"alert(1)\"></svg>"
                .getBytes(StandardCharsets.UTF_8);
        assertThrows(StorageProcessingException.class,
                () -> validator.validateBytes(svgPayload, "logo.svg", "image/svg+xml"));

        byte[] htmlPayload = "<!DOCTYPE html><html><body><script>alert(1)</script></body></html>"
                .getBytes(StandardCharsets.UTF_8);
        assertThrows(StorageProcessingException.class,
                () -> validator.validateBytes(htmlPayload, "fake.png", "image/png"));

        // Blocked extension even when bytes are valid PNG
        assertThrows(StorageProcessingException.class,
                () -> validator.validateBytes(validPng, "shell.svg", "image/png"));
    }

    @Test
    void validator_blocksOversizedFileAndImageBombDimensionsBeforeDecode() {
        byte[] tooBig = new byte[(int) ImageSecurityValidator.MAX_FILE_SIZE_BYTES + 1];
        assertThrows(StorageProcessingException.class,
                () -> validator.validateBytes(tooBig, "huge.png", "image/png"));

        // Minimal PNG header claiming 5000x5000 dimensions (image bomb)
        byte[] bombPng = createPngHeaderOnly(5000, 5000);
        StorageProcessingException ex = assertThrows(StorageProcessingException.class,
                () -> validator.validateBytes(bombPng, "bomb.png", "image/png"));
        assertTrue(ex.getMessage().contains("5000x5000"));
    }

    @Test
    void sanitizer_resizesLargeImageToMax1200AndStripsTrailingPolyglot() throws Exception {
        byte[] largePng = createPngBytes(2000, 1000);
        byte[] polyglotTrailer = "<script>alert('xss')</script>".getBytes(StandardCharsets.UTF_8);
        byte[] combined = new byte[largePng.length + polyglotTrailer.length];
        System.arraycopy(largePng, 0, combined, 0, largePng.length);
        System.arraycopy(polyglotTrailer, 0, combined, largePng.length, polyglotTrailer.length);

        ImageSecurityValidator.ValidatedImage validated = validator.validateBytes(combined, "banner.png", "image/png");
        ImageSanitizerProcessor.SanitizedImage cleaned = sanitizer.sanitize(validated);

        assertEquals(1200, cleaned.width());
        assertEquals(600, cleaned.height());
        assertEquals("image/png", cleaned.contentType());
        String asLatin1 = new String(cleaned.bytes(), StandardCharsets.ISO_8859_1);
        assertFalse(asLatin1.contains("<script>"), "Polyglot script payload must be stripped on re-encode");
    }

    @Test
    void databaseMediaStorage_deduplicatesBySha256() throws Exception {
        DatabaseMediaStorageService service = new DatabaseMediaStorageService(
                validator, sanitizer, mediaAssetRepository);

        byte[] pngBytes = createPngBytes(120, 120);
        MockMultipartFile file = new MockMultipartFile("file", "product.png", "image/png", pngBytes);

        when(mediaAssetRepository.findBySha256(any())).thenReturn(Optional.empty());
        when(mediaAssetRepository.save(any(MediaAsset.class))).thenAnswer(inv -> {
            MediaAsset asset = inv.getArgument(0);
            asset.setId("uuid-media-1");
            return asset;
        });

        MediaUploadResponse first = service.store(file, "admin");
        assertFalse(first.isDeduplicated());
        assertEquals("/api/v1/media/uuid-media-1", first.getUrl());
        assertNotNull(first.getEtag());

        MediaAsset stored = MediaAsset.builder()
                .id("uuid-media-1")
                .sha256(first.getSha256())
                .contentType(first.getContentType())
                .sizeBytes(first.getSizeBytes())
                .etag(first.getEtag())
                .width(first.getWidth())
                .height(first.getHeight())
                .build();
        when(mediaAssetRepository.findBySha256(first.getSha256())).thenReturn(Optional.of(stored));

        MediaUploadResponse second = service.store(file, "staff");
        assertTrue(second.isDeduplicated());
        assertEquals("uuid-media-1", second.getId());
        verify(mediaAssetRepository, times(1)).save(any(MediaAsset.class));
    }

    @Test
    void mediaController_enforcesSecurityAnnotationsHeadersAndEtag304() throws Exception {
        Method uploadMethod = MediaController.class.getMethod("upload", MultipartFile.class, Authentication.class);
        PreAuthorize preAuth = uploadMethod.getAnnotation(PreAuthorize.class);
        RateLimit rateLimit = uploadMethod.getAnnotation(RateLimit.class);
        assertNotNull(preAuth);
        assertEquals(VaiTro.PRE_AUTH_ADMIN_STAFF, preAuth.value());
        assertNotNull(rateLimit);

        MediaController controller = new MediaController(mediaStorageService);
        byte[] body = new byte[]{1, 2, 3, 4};
        MediaAsset asset = MediaAsset.builder()
                .id("media-1")
                .contentType("image/png")
                .sizeBytes(4L)
                .etag("\"abcdef0123456789\"")
                .data(body)
                .build();
        when(mediaStorageService.findById("media-1")).thenReturn(Optional.of(asset));

        ResponseEntity<byte[]> okResponse = controller.serve("media-1", null);
        assertEquals(HttpStatus.OK, okResponse.getStatusCode());
        assertArrayEquals(body, okResponse.getBody());
        assertEquals("nosniff", okResponse.getHeaders().getFirst("X-Content-Type-Options"));
        assertEquals("default-src 'none'; sandbox", okResponse.getHeaders().getFirst("Content-Security-Policy"));
        String cacheControl = okResponse.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL);
        assertNotNull(cacheControl);
        assertTrue(cacheControl.contains("max-age=31536000"));
        assertTrue(cacheControl.contains("immutable"));

        ResponseEntity<byte[]> notModified = controller.serve("media-1", "\"abcdef0123456789\"");
        assertEquals(HttpStatus.NOT_MODIFIED, notModified.getStatusCode());
        assertNull(notModified.getBody());

        when(mediaStorageService.findById("missing")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, controller.serve("missing", null).getStatusCode());
    }

    @Test
    void sanitizer_rejectsMalformedWebpOverflowAndClearsVp8xExifFlag() {
        // 1. Crafted WEBP with 0x7FFFFFFF RIFF size (int overflow) and no image bitstream chunk
        byte[] overflowWebp = new byte[30];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, overflowWebp, 0, 4);
        overflowWebp[4] = (byte) 0xFF;
        overflowWebp[5] = (byte) 0xFF;
        overflowWebp[6] = (byte) 0xFF;
        overflowWebp[7] = (byte) 0x7F;
        System.arraycopy("WEBP".getBytes(StandardCharsets.US_ASCII), 0, overflowWebp, 8, 4);
        System.arraycopy("VP8X".getBytes(StandardCharsets.US_ASCII), 0, overflowWebp, 12, 4);
        overflowWebp[16] = 10; // chunk size 10
        overflowWebp[20] = 0x08; // EXIF flag set
        overflowWebp[24] = 99; // width - 1 = 99 -> 100px
        overflowWebp[27] = 99; // height - 1 = 99 -> 100px

        ImageSecurityValidator.ValidatedImage validatedOverflow =
                validator.validateBytes(overflowWebp, "craft.webp", "image/webp");
        assertThrows(StorageProcessingException.class, () -> sanitizer.sanitize(validatedOverflow));

        // 2. Valid VP8X + EXIF + VP8  -> EXIF chunk stripped AND VP8X EXIF flag bit cleared
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.writeBytes("WEBP".getBytes(StandardCharsets.US_ASCII));
        // VP8X chunk (size 10)
        body.writeBytes("VP8X".getBytes(StandardCharsets.US_ASCII));
        body.writeBytes(new byte[]{10, 0, 0, 0});
        body.writeBytes(new byte[]{0x2C, 0, 0, 0, 99, 0, 0, 99, 0, 0}); // flags: ICCP|EXIF|XMP = 0x2C
        // EXIF chunk (size 4)
        body.writeBytes("EXIF".getBytes(StandardCharsets.US_ASCII));
        body.writeBytes(new byte[]{4, 0, 0, 0});
        body.writeBytes("GPS!".getBytes(StandardCharsets.US_ASCII));
        // Minimal VP8  bitstream chunk (size 4)
        body.writeBytes("VP8 ".getBytes(StandardCharsets.US_ASCII));
        body.writeBytes(new byte[]{4, 0, 0, 0});
        body.writeBytes(new byte[]{1, 2, 3, 4});

        byte[] bodyBytes = body.toByteArray();
        ByteArrayOutputStream riff = new ByteArrayOutputStream();
        riff.writeBytes("RIFF".getBytes(StandardCharsets.US_ASCII));
        riff.write(bodyBytes.length & 0xFF);
        riff.write((bodyBytes.length >>> 8) & 0xFF);
        riff.write((bodyBytes.length >>> 16) & 0xFF);
        riff.write((bodyBytes.length >>> 24) & 0xFF);
        riff.writeBytes(bodyBytes);

        ImageSecurityValidator.ValidatedImage validWebp =
                validator.validateBytes(riff.toByteArray(), "photo.webp", "image/webp");
        ImageSanitizerProcessor.SanitizedImage cleaned = sanitizer.sanitize(validWebp);
        String cleanedAscii = new String(cleaned.bytes(), StandardCharsets.ISO_8859_1);
        assertFalse(cleanedAscii.contains("EXIF"), "EXIF chunk must be stripped");
        assertFalse(cleanedAscii.contains("GPS!"), "EXIF payload must be stripped");
        assertTrue(cleanedAscii.contains("VP8 "), "Image bitstream chunk must be preserved");
        assertEquals(0, cleaned.bytes()[20] & (0x20 | 0x08 | 0x04), "VP8X metadata flags must be cleared");
    }

    @Test
    void databaseMediaStorage_handlesConcurrentSha256DuplicateGracefully() throws Exception {
        DatabaseMediaStorageService service = new DatabaseMediaStorageService(
                validator, sanitizer, mediaAssetRepository);

        byte[] pngBytes = createPngBytes(64, 64);
        MockMultipartFile file = new MockMultipartFile("file", "dup.png", "image/png", pngBytes);

        MediaAsset existing = MediaAsset.builder()
                .id("uuid-concurrent-1")
                .sha256("dummy")
                .contentType("image/png")
                .sizeBytes((long) pngBytes.length)
                .etag("\"1234567890abcdef\"")
                .width(64)
                .height(64)
                .build();

        when(mediaAssetRepository.findBySha256(any()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existing));
        when(mediaAssetRepository.save(any(MediaAsset.class)))
                .thenThrow(new DataIntegrityViolationException("uk_media_asset_sha256"));

        MediaUploadResponse response = service.store(file, "admin");
        assertTrue(response.isDeduplicated());
        assertEquals("uuid-concurrent-1", response.getId());
    }

    @Test
    void databaseMediaStorage_listsProjectedMetadataAndDeletesById() throws Exception {
        DatabaseMediaStorageService service = new DatabaseMediaStorageService(
                validator, sanitizer, mediaAssetRepository);

        MediaAssetRepository.MediaAssetSummaryProjection projection = mock(
                MediaAssetRepository.MediaAssetSummaryProjection.class);
        when(projection.getId()).thenReturn("media-list-1");
        when(projection.getOriginalFilename()).thenReturn("shoe.png");
        when(projection.getContentType()).thenReturn("image/png");
        when(projection.getSizeBytes()).thenReturn(2048L);
        when(projection.getEtag()).thenReturn("\"abc\"");
        when(projection.getSha256()).thenReturn("deadbeef");
        when(projection.getWidth()).thenReturn(400);
        when(projection.getHeight()).thenReturn(400);
        when(projection.getCreatedBy()).thenReturn("admin");
        when(projection.getCreatedAt()).thenReturn(1700000000000L);

        Page<MediaAssetRepository.MediaAssetSummaryProjection> page = new PageImpl<>(
                java.util.List.of(projection), PageRequest.of(0, 20), 1);
        when(mediaAssetRepository.findAllSummaries(any(Pageable.class))).thenReturn(page);

        Page<MediaAssetSummaryResponse> listed = service.list(PageRequest.of(0, 20));
        assertEquals(1, listed.getTotalElements());
        MediaAssetSummaryResponse item = listed.getContent().get(0);
        assertEquals("/api/v1/media/media-list-1", item.getUrl());
        assertEquals("shoe.png", item.getOriginalFilename());
        assertEquals(2048L, item.getSizeBytes());

        Method listMethod = MediaController.class.getMethod("list", int.class, int.class);
        Method deleteMethod = MediaController.class.getMethod("delete", String.class);
        assertEquals(VaiTro.PRE_AUTH_ADMIN_STAFF, listMethod.getAnnotation(PreAuthorize.class).value());
        assertEquals(VaiTro.PRE_AUTH_ADMIN_STAFF, deleteMethod.getAnnotation(PreAuthorize.class).value());

        MediaController controller = new MediaController(mediaStorageService);
        when(mediaStorageService.list(PageRequest.of(0, 100))).thenReturn(listed);
        ResponseEntity<ApiResponse<Page<MediaAssetSummaryResponse>>> listResp = controller.list(-3, 500);
        assertEquals(HttpStatus.OK, listResp.getStatusCode());
        assertEquals(1, listResp.getBody().getData().getTotalElements());

        ResponseEntity<ApiResponse<Void>> deleteResp = controller.delete("media-list-1");
        assertEquals(HttpStatus.OK, deleteResp.getStatusCode());
        verify(mediaStorageService).deleteById("media-list-1");
    }

    private byte[] createPngBytes(int width, int height) throws Exception {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    private byte[] createPngHeaderOnly(int width, int height) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        // PNG signature
        baos.writeBytes(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        // IHDR length = 13
        baos.writeBytes(ByteBuffer.allocate(4).putInt(13).array());
        byte[] ihdr = new byte[17];
        ihdr[0] = 'I';
        ihdr[1] = 'H';
        ihdr[2] = 'D';
        ihdr[3] = 'R';
        ByteBuffer.wrap(ihdr, 4, 4).putInt(width);
        ByteBuffer.wrap(ihdr, 8, 4).putInt(height);
        ihdr[12] = 8; // bit depth
        ihdr[13] = 2; // color type RGB
        baos.writeBytes(ihdr);
        CRC32 crc = new CRC32();
        crc.update(ihdr);
        baos.writeBytes(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
        return baos.toByteArray();
    }
}
