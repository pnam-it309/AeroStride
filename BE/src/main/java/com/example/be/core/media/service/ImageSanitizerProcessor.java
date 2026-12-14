package com.example.be.core.media.service;

import com.example.be.infrastructure.exceptions.StorageProcessingException;
import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Set;

/**
 * Re-encodes and resizes validated images (max 1200px longest side) via ImageIO so all
 * EXIF metadata, GPS coordinates, comments, and trailing polyglot payloads are stripped.
 */
@Component
public class ImageSanitizerProcessor {

    public static final int MAX_OUTPUT_DIMENSION_PX = 1200;
    private static final float JPEG_QUALITY = 0.85f;
    private static final Set<String> SAFE_WEBP_CHUNKS = Set.of("VP8 ", "VP8L", "VP8X", "ALPH", "ANIM", "ANMF");

    public record SanitizedImage(
            byte[] bytes,
            String contentType,
            int width,
            int height
    ) {}

    public SanitizedImage sanitize(ImageSecurityValidator.ValidatedImage validated) {
        if (validated.format() == ImageSecurityValidator.ImageFormat.WEBP) {
            return sanitizeWebp(validated);
        }

        BufferedImage source;
        try {
            source = ImageIO.read(new ByteArrayInputStream(validated.bytes()));
        } catch (IOException e) {
            throw new StorageProcessingException("Failed to decode image for sanitization", e);
        }
        if (source == null) {
            throw new StorageProcessingException("Unable to decode image content");
        }

        int srcW = source.getWidth();
        int srcH = source.getHeight();
        int[] target = computeTargetDimensions(srcW, srcH);

        boolean preserveAlpha = validated.format() == ImageSecurityValidator.ImageFormat.PNG
                || validated.format() == ImageSecurityValidator.ImageFormat.GIF;
        int imageType = preserveAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;

        BufferedImage cleanCanvas = new BufferedImage(target[0], target[1], imageType);
        Graphics2D g2d = cleanCanvas.createGraphics();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (!preserveAlpha) {
                g2d.setColor(java.awt.Color.WHITE);
                g2d.fillRect(0, 0, target[0], target[1]);
            }
            g2d.drawImage(source, 0, 0, target[0], target[1], null);
        } finally {
            g2d.dispose();
        }

        String outputFormat = preserveAlpha ? "png" : "jpg";
        String outputContentType = preserveAlpha ? "image/png" : "image/jpeg";
        byte[] encoded = encodeCleanImage(cleanCanvas, outputFormat);

        return new SanitizedImage(encoded, outputContentType, target[0], target[1]);
    }

    private int[] computeTargetDimensions(int width, int height) {
        if (width <= MAX_OUTPUT_DIMENSION_PX && height <= MAX_OUTPUT_DIMENSION_PX) {
            return new int[]{width, height};
        }
        double scale = Math.min(
                (double) MAX_OUTPUT_DIMENSION_PX / width,
                (double) MAX_OUTPUT_DIMENSION_PX / height
        );
        int targetW = Math.max(1, (int) Math.round(width * scale));
        int targetH = Math.max(1, (int) Math.round(height * scale));
        return new int[]{targetW, targetH};
    }

    private byte[] encodeCleanImage(BufferedImage image, String formatName) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            if ("jpg".equals(formatName)) {
                Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
                if (writers.hasNext()) {
                    ImageWriter writer = writers.next();
                    try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
                        writer.setOutput(ios);
                        ImageWriteParam param = writer.getDefaultWriteParam();
                        if (param.canWriteCompressed()) {
                            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                            param.setCompressionQuality(JPEG_QUALITY);
                        }
                        writer.write(null, new IIOImage(image, null, null), param);
                    } finally {
                        writer.dispose();
                    }
                    return baos.toByteArray();
                }
            }

            if (!ImageIO.write(image, formatName, baos)) {
                throw new StorageProcessingException("No ImageIO writer found for format: " + formatName);
            }
            return baos.toByteArray();
        } catch (IOException e) {
            throw new StorageProcessingException("Failed to re-encode sanitized image", e);
        }
    }

    /**
     * Strips EXIF, XMP, ICCP metadata chunks and any trailing polyglot bytes from a RIFF/WEBP container
     * without requiring external native libraries.
     */
    private SanitizedImage sanitizeWebp(ImageSecurityValidator.ValidatedImage validated) {
        byte[] raw = validated.bytes();
        ByteArrayOutputStream payload = new ByteArrayOutputStream();
        payload.writeBytes("WEBP".getBytes(StandardCharsets.US_ASCII));

        long riffDeclaredSize = Integer.toUnsignedLong(readLittleEndianInt(raw, 4));
        if (riffDeclaredSize < 4L) {
            throw new StorageProcessingException("Malformed WEBP RIFF header size");
        }
        int limit = (int) Math.min(raw.length, 8L + riffDeclaredSize);
        int offset = 12;
        boolean hasImageBitstream = false;

        while (offset + 8 <= limit) {
            String fourCc = new String(raw, offset, 4, StandardCharsets.US_ASCII);
            long chunkSizeLong = Integer.toUnsignedLong(readLittleEndianInt(raw, offset + 4));
            if (chunkSizeLong > limit - offset - 8L) {
                throw new StorageProcessingException("Malformed WEBP chunk structure");
            }
            int chunkSize = (int) chunkSizeLong;
            int paddedSize = chunkSize + (chunkSize & 1);
            if (SAFE_WEBP_CHUNKS.contains(fourCc)) {
                if ("VP8 ".equals(fourCc) || "VP8L".equals(fourCc) || "ANMF".equals(fourCc)) {
                    hasImageBitstream = true;
                }
                int copyLen = 8 + Math.min(paddedSize, limit - offset - 8);
                byte[] chunkCopy = java.util.Arrays.copyOfRange(raw, offset, offset + copyLen);
                // Clear ICCP (0x20), EXIF (0x08), and XMP (0x04) flags in VP8X since those chunks are stripped
                if ("VP8X".equals(fourCc) && chunkCopy.length >= 18) {
                    chunkCopy[8] = (byte) (chunkCopy[8] & ~(0x20 | 0x08 | 0x04));
                }
                payload.writeBytes(chunkCopy);
                if ((chunkSize & 1) == 1 && offset + 8 + chunkSize == limit) {
                    payload.write(0);
                }
            }
            offset += 8 + paddedSize;
        }

        if (!hasImageBitstream) {
            throw new StorageProcessingException("WEBP container does not contain a valid image bitstream chunk");
        }

        byte[] body = payload.toByteArray();
        ByteArrayOutputStream result = new ByteArrayOutputStream(body.length + 8);
        result.writeBytes("RIFF".getBytes(StandardCharsets.US_ASCII));
        writeLittleEndianInt(result, body.length);
        result.writeBytes(body);

        return new SanitizedImage(result.toByteArray(), "image/webp", validated.width(), validated.height());
    }

    private int readLittleEndianInt(byte[] data, int offset) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16)
                | ((data[offset + 3] & 0xFF) << 24);
    }

    private void writeLittleEndianInt(ByteArrayOutputStream out, int value) {
        out.write(value & 0xFF);
        out.write((value >>> 8) & 0xFF);
        out.write((value >>> 16) & 0xFF);
        out.write((value >>> 24) & 0xFF);
    }
}
