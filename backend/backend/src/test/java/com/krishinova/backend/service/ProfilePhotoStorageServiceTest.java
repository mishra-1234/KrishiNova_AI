package com.krishinova.backend.service;

import com.krishinova.backend.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfilePhotoStorageServiceTest {

    @TempDir
    Path tempDir;

    private byte[] minimalJpeg() {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
    }

    private byte[] minimalPng() {
        return new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
    }

    private byte[] minimalWebp() {
        return new byte[]{'R', 'I', 'F', 'F', 0x12, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};
    }

    @Test
    void storeLoadAndDelete_validJpegPngWebp_succeedsWithSafeUniqueFilename() throws Exception {
        ProfilePhotoStorageService storage = new ProfilePhotoStorageService(tempDir.toString());

        MockMultipartFile jpeg = new MockMultipartFile("photo", "../../evil name.JPG", "image/jpeg", minimalJpeg());
        ProfilePhotoStorageService.StoredProfilePhoto storedJpeg = storage.storePhoto(jpeg);
        assertTrue(storedJpeg.fileName().endsWith(".jpg"));
        assertFalse(storedJpeg.fileName().contains(".."));
        assertEquals("image/jpeg", storedJpeg.contentType());

        Resource loadedJpeg = storage.loadPhotoAsResource(storedJpeg.fileName());
        try (InputStream in = loadedJpeg.getInputStream()) {
            assertArrayEquals(minimalJpeg(), in.readAllBytes());
        }

        MockMultipartFile png = new MockMultipartFile("photo", "farmer.png", "image/png", minimalPng());
        ProfilePhotoStorageService.StoredProfilePhoto storedPng = storage.storePhoto(png);
        assertTrue(storedPng.fileName().endsWith(".png"));
        assertEquals("image/png", storedPng.contentType());

        MockMultipartFile webp = new MockMultipartFile("photo", "farmer.webp", "image/webp", minimalWebp());
        ProfilePhotoStorageService.StoredProfilePhoto storedWebp = storage.storePhoto(webp);
        assertTrue(storedWebp.fileName().endsWith(".webp"));
        assertEquals("image/webp", storedWebp.contentType());

        storage.deleteQuietly(storedJpeg.fileName());
        assertFalse(Files.exists(tempDir.resolve(storedJpeg.fileName())));
    }

    @Test
    void storePhoto_rejectsUnsupportedTypeOrDisguisedBytes() {
        ProfilePhotoStorageService storage = new ProfilePhotoStorageService(tempDir.toString());

        MockMultipartFile gif = new MockMultipartFile(
                "photo", "avatar.gif", "image/gif", "GIF89a".getBytes(StandardCharsets.US_ASCII));
        assertThrows(BadRequestException.class, () -> storage.storePhoto(gif));

        MockMultipartFile disguised = new MockMultipartFile(
                "photo", "payload.jpg", "image/jpeg", "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));
        assertThrows(BadRequestException.class, () -> storage.storePhoto(disguised));
    }

    @Test
    void storePhoto_rejectsOversizedFileOver5Mb() {
        ProfilePhotoStorageService storage = new ProfilePhotoStorageService(tempDir.toString());

        byte[] oversized = new byte[(int) ProfilePhotoStorageService.MAX_FILE_SIZE_BYTES + 1];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;

        MockMultipartFile file = new MockMultipartFile("photo", "large.jpg", "image/jpeg", oversized);
        assertThrows(BadRequestException.class, () -> storage.storePhoto(file));
    }

    @Test
    void loadPhotoAsResource_rejectsPathTraversal() {
        ProfilePhotoStorageService storage = new ProfilePhotoStorageService(tempDir.toString());

        assertThrows(BadRequestException.class, () -> storage.loadPhotoAsResource("../application.properties"));
        assertThrows(BadRequestException.class, () -> storage.loadPhotoAsResource("sub/photo.jpg"));
    }
}
