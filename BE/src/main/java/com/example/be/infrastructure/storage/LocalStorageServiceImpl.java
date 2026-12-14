package com.example.be.infrastructure.storage;

import com.example.be.core.storage.StorageService;
import com.example.be.core.storage.dto.FileUploadResult;
import com.example.be.infrastructure.exceptions.StorageProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * StorageService mặc định (đã bỏ Cloudinary). Lưu file multipart xuống đĩa cục bộ và
 * phục vụ qua /uploads/**. Ảnh sản phẩm/avatar chính đã chuyển sang lưu base64 trong DB;
 * bean này chỉ còn phục vụ các luồng upload multipart còn lại.
 */
@Service
@Primary
@RequiredArgsConstructor
@Slf4j
public class LocalStorageServiceImpl implements StorageService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp", ".gif", ".pdf");

    @Value("${app.base_url}")
    private String appBaseUrl;

    @Value("${app.local-upload-dir}")
    private String localUploadDir;

    @Override
    public FileUploadResult uploadFile(MultipartFile file, String folderName) {
        if (file == null || file.isEmpty()) {
            throw new StorageProcessingException("Uploaded file is empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new StorageProcessingException("Uploaded file exceeds maximum allowed size of 10MB");
        }

        String sanitizedFolder = sanitizeFolder(folderName);
        String extension = extractExtension(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new StorageProcessingException(
                    "Unsupported file extension '" + extension + "'. Allowed extensions: " + ALLOWED_EXTENSIONS);
        }

        String contentType = file.getContentType();
        if (StringUtils.hasText(contentType)) {
            String lowerCt = contentType.toLowerCase(Locale.ROOT);
            boolean validContentType = ".pdf".equals(extension)
                    ? "application/pdf".equals(lowerCt)
                    : lowerCt.startsWith("image/");
            if (!validContentType) {
                throw new StorageProcessingException("Content type '" + contentType + "' does not match extension '" + extension + "'");
            }
        }

        String generatedFileName = UUID.randomUUID() + extension;
        Path rootPath = Paths.get(localUploadDir).toAbsolutePath().normalize();
        Path targetDirectory = rootPath.resolve(sanitizedFolder).normalize();
        Path targetFile = targetDirectory.resolve(generatedFileName).normalize();

        if (!targetFile.startsWith(rootPath)) {
            throw new StorageProcessingException("Invalid upload target path");
        }

        try {
            Files.createDirectories(targetDirectory);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }

            String publicId = sanitizedFolder + "/" + generatedFileName;
            return FileUploadResult.builder()
                    .fileUrl("/uploads/" + publicId)
                    .publicId(publicId)
                    .format(extension.isBlank() ? null : extension.substring(1))
                    .build();
        } catch (IOException e) {
            log.error("Failed to store local upload in folder [{}]", sanitizedFolder, e);
            throw new StorageProcessingException("Failed to store file locally", e);
        }
    }

    @Override
    public void deleteFile(String publicId) {
        if (!StringUtils.hasText(publicId)) {
            return;
        }
        if (publicId.contains("..") || publicId.startsWith("/") || publicId.startsWith("\\")) {
            throw new StorageProcessingException("Invalid file path");
        }

        Path rootPath = Paths.get(localUploadDir).toAbsolutePath().normalize();
        Path targetFile = rootPath.resolve(publicId).normalize();

        if (!targetFile.startsWith(rootPath)) {
            throw new StorageProcessingException("Invalid file path");
        }

        try {
            Files.deleteIfExists(targetFile);
        } catch (IOException e) {
            log.error("Failed to delete local file [{}]", publicId, e);
            throw new StorageProcessingException("Failed to delete local file", e);
        }
    }

    private String sanitizeFolder(String folderName) {
        String fallback = "aerostride/general";
        if (!StringUtils.hasText(folderName)) {
            return fallback;
        }

        String normalized = folderName.trim()
                .replace('\\', '/')
                .replaceAll("\\.\\.+", "")
                .replaceAll("/+", "/")
                .replaceAll("^[./]+", "")
                .replaceAll("[^a-zA-Z0-9/_-]", "-");

        return StringUtils.hasText(normalized) ? normalized : fallback;
    }

    private String extractExtension(String originalFileName) {
        if (!StringUtils.hasText(originalFileName) || !originalFileName.contains(".")) {
            return "";
        }
        return originalFileName.substring(originalFileName.lastIndexOf('.'));
    }
}
