package com.example.be.unit.service;

import com.example.be.core.storage.dto.FileUploadResult;
import com.example.be.infrastructure.exceptions.StorageProcessingException;
import com.example.be.infrastructure.storage.LocalStorageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalStorageServiceImplTest {

    @TempDir
    Path tempDir;

    private LocalStorageServiceImpl storageService;

    @BeforeEach
    void setUp() {
        storageService = new LocalStorageServiceImpl();
        ReflectionTestUtils.setField(storageService, "appBaseUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(storageService, "localUploadDir", tempDir.toString());
    }

    @Test
    void uploadFile_rejectsDisallowedExtensionAndContentTypeMismatch() {
        MockMultipartFile htmlFile = new MockMultipartFile("file", "xss.html", "text/html", "<script>alert(1)</script>".getBytes());
        assertThrows(StorageProcessingException.class, () -> storageService.uploadFile(htmlFile, "general"));

        MockMultipartFile svgFile = new MockMultipartFile("file", "icon.svg", "image/svg+xml", "<svg></svg>".getBytes());
        assertThrows(StorageProcessingException.class, () -> storageService.uploadFile(svgFile, "general"));

        MockMultipartFile spoofedPng = new MockMultipartFile("file", "fake.png", "text/html", "<html>".getBytes());
        assertThrows(StorageProcessingException.class, () -> storageService.uploadFile(spoofedPng, "general"));
    }

    @Test
    void uploadFile_acceptsValidImageAndDeleteWorks() {
        MockMultipartFile pngFile = new MockMultipartFile("file", "shoe.png", "image/png", new byte[]{1, 2, 3, 4});
        FileUploadResult res = storageService.uploadFile(pngFile, "products");

        assertTrue(res.getFileUrl().startsWith("/uploads/products/"));
        assertTrue(res.getFileUrl().endsWith(".png"));
        assertTrue(Files.exists(tempDir.resolve(res.getPublicId())));

        assertThrows(StorageProcessingException.class, () -> storageService.deleteFile("../secret.txt"));

        storageService.deleteFile(res.getPublicId());
        assertFalse(Files.exists(tempDir.resolve(res.getPublicId())));
    }
}
