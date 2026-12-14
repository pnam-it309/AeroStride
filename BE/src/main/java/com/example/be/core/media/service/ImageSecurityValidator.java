package com.example.be.core.media.service;

import com.example.be.infrastructure.exceptions.StorageProcessingException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

/**
 * Validates uploaded images following Microsoft File Upload Security Considerations:
 * - Strict size bound (<= 5MB)
 * - Explicit blocklist for active/scriptable content (SVG, HTML, XML)
 * - Magic-byte verification (JPEG, PNG, WEBP, GIF) instead of trusting Content-Type or extension
 * - Pre-decode pixel dimension check (<= 4096x4096) to mitigate decompression / image bombs
 */
@Component
public class ImageSecurityValidator {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    public static final int MAX_DIMENSION_PX = 4096;
    public static final long MAX_TOTAL_PIXELS = (long) MAX_DIMENSION_PX * MAX_DIMENSION_PX;

    private static final Set<String> BLOCKED_EXTENSIONS = Set.of(
            ".svg", ".svgz", ".html", ".htm", ".xhtml", ".xml", ".js", ".mjs", ".php", ".jsp"
    );

    public enum ImageFormat {
        JPEG("image/jpeg", "jpg"),
        PNG("image/png", "png"),
        GIF("image/gif", "gif"),
        WEBP("image/webp", "webp");

        private final String mimeType;
        private final String formatName;

        ImageFormat(String mimeType, String formatName) {
            this.mimeType = mimeType;
            this.formatName = formatName;
        }

        public String getMimeType() {
            return mimeType;
        }

        public String getFormatName() {
            return formatName;
        }
    }

    public record ValidatedImage(
            byte[] bytes,
            ImageFormat format,
            int width,
            int height,
            String sanitizedFilename
    ) {}

    public ValidatedImage validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new StorageProcessingException("Uploaded image file is empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new StorageProcessingException(
                    "Uploaded image size (" + file.getSize() + " bytes) exceeds maximum allowed 5MB");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new StorageProcessingException("Failed to read uploaded image bytes", e);
        }

        return validateBytes(bytes, file.getOriginalFilename(), file.getContentType());
    }

    public ValidatedImage validateBytes(byte[] bytes, String originalFilename, String contentType) {
        if (bytes == null || bytes.length == 0) {
            throw new StorageProcessingException("Uploaded image payload is empty");
        }
        if (bytes.length > MAX_FILE_SIZE_BYTES) {
            throw new StorageProcessingException(
                    "Uploaded image payload (" + bytes.length + " bytes) exceeds maximum allowed 5MB");
        }

        rejectBlockedTypes(bytes, originalFilename, contentType);

        ImageFormat format = detectFormatByMagicBytes(bytes);
        if (format == null) {
            throw new StorageProcessingException(
                    "Unsupported or spoofed image format. Allowed magic bytes: JPEG, PNG, WEBP, GIF");
        }

        int[] dimensions = readDimensionsBeforeDecode(bytes, format);
        int width = dimensions[0];
        int height = dimensions[1];
        if (width <= 0 || height <= 0) {
            throw new StorageProcessingException("Unable to read valid image dimensions");
        }
        if (width > MAX_DIMENSION_PX || height > MAX_DIMENSION_PX
                || (long) width * height > MAX_TOTAL_PIXELS) {
            throw new StorageProcessingException(
                    "Image dimensions (" + width + "x" + height + ") exceed maximum allowed "
                            + MAX_DIMENSION_PX + "x" + MAX_DIMENSION_PX + " pixels");
        }

        return new ValidatedImage(bytes, format, width, height, sanitizeFilename(originalFilename));
    }

    private void rejectBlockedTypes(byte[] bytes, String originalFilename, String contentType) {
        if (StringUtils.hasText(originalFilename)) {
            String lowerName = originalFilename.trim().toLowerCase(Locale.ROOT);
            for (String blockedExt : BLOCKED_EXTENSIONS) {
                if (lowerName.endsWith(blockedExt)) {
                    throw new StorageProcessingException(
                            "Blocked file extension '" + blockedExt + "' is not allowed for image upload");
                }
            }
        }

        if (StringUtils.hasText(contentType)) {
            String lowerCt = contentType.trim().toLowerCase(Locale.ROOT);
            if (lowerCt.contains("svg") || lowerCt.contains("html") || lowerCt.contains("xml")
                    || lowerCt.contains("javascript")) {
                throw new StorageProcessingException(
                        "Blocked content type '" + contentType + "' is not allowed for image upload");
            }
        }

        int probeLen = Math.min(bytes.length, 256);
        String headerAscii = new String(bytes, 0, probeLen, StandardCharsets.UTF_8)
                .trim()
                .toLowerCase(Locale.ROOT);
        if (headerAscii.startsWith("<svg")
                || headerAscii.startsWith("<?xml")
                || headerAscii.startsWith("<!doctype")
                || headerAscii.startsWith("<html")
                || headerAscii.startsWith("<script")
                || headerAscii.contains("<svg")) {
            throw new StorageProcessingException("Active markup payload (SVG/HTML/XML) is blocked");
        }
    }

    private ImageFormat detectFormatByMagicBytes(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return ImageFormat.JPEG;
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return ImageFormat.PNG;
        }
        if (bytes.length >= 6
                && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8'
                && (bytes[4] == '7' || bytes[4] == '9') && bytes[5] == 'a') {
            return ImageFormat.GIF;
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return ImageFormat.WEBP;
        }
        return null;
    }

    /**
     * Reads image width & height from header metadata without allocating the full pixel raster,
     * preventing memory exhaustion from image bombs.
     */
    private int[] readDimensionsBeforeDecode(byte[] bytes, ImageFormat format) {
        if (format == ImageFormat.WEBP) {
            return readWebpDimensions(bytes);
        }

        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (iis == null) {
                throw new StorageProcessingException("Could not open image header stream");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new StorageProcessingException("No ImageReader available for format " + format);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                return new int[]{reader.getWidth(0), reader.getHeight(0)};
            } finally {
                reader.dispose();
            }
        } catch (StorageProcessingException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageProcessingException("Corrupted or unreadable image header", e);
        }
    }

    private int[] readWebpDimensions(byte[] bytes) {
        if (bytes.length < 30) {
            throw new StorageProcessingException("Truncated WEBP image header");
        }
        String chunkHeader = new String(bytes, 12, 4, StandardCharsets.US_ASCII);
        if ("VP8X".equals(chunkHeader)) {
            int width = 1 + ((bytes[24] & 0xFF) | ((bytes[25] & 0xFF) << 8) | ((bytes[26] & 0xFF) << 16));
            int height = 1 + ((bytes[27] & 0xFF) | ((bytes[28] & 0xFF) << 8) | ((bytes[29] & 0xFF) << 16));
            return new int[]{width, height};
        }
        if ("VP8L".equals(chunkHeader)) {
            if (bytes[20] != 0x2F) {
                throw new StorageProcessingException("Invalid VP8L WEBP signature");
            }
            int b1 = bytes[21] & 0xFF;
            int b2 = bytes[22] & 0xFF;
            int b3 = bytes[23] & 0xFF;
            int b4 = bytes[24] & 0xFF;
            int width = 1 + (((b2 & 0x3F) << 8) | b1);
            int height = 1 + (((b4 & 0x0F) << 10) | (b3 << 2) | ((b2 & 0xC0) >> 6));
            return new int[]{width, height};
        }
        if ("VP8 ".equals(chunkHeader)) {
            int width = ((bytes[26] & 0xFF) | ((bytes[27] & 0xFF) << 8)) & 0x3FFF;
            int height = ((bytes[28] & 0xFF) | ((bytes[29] & 0xFF) << 8)) & 0x3FFF;
            return new int[]{width, height};
        }
        throw new StorageProcessingException("Unsupported WEBP chunk type: " + chunkHeader);
    }

    private String sanitizeFilename(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            return "image";
        }
        String base = originalFilename.replace('\\', '/');
        int lastSlash = base.lastIndexOf('/');
        if (lastSlash >= 0) {
            base = base.substring(lastSlash + 1);
        }
        String cleaned = base.replaceAll("[^a-zA-Z0-9._-]", "_");
        return cleaned.length() > 180 ? cleaned.substring(0, 180) : cleaned;
    }
}
