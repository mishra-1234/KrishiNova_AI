package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse;
import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse.DiseaseCandidate;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import com.krishinova.backend.repository.DiseaseDetectionRepository;
import com.krishinova.backend.service.provider.AiProviderClient;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RiceDiseaseServiceUnitTest {

    @Mock
    private DiseaseDetectionRepository detectionRepository;
    @Mock
    private AiProviderClient aiProviderClient;
    @Mock
    private FarmerLookupHelper lookupHelper;

    @TempDir
    Path tempUploadDir;

    private DiseaseServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DiseaseServiceImpl(
                detectionRepository, aiProviderClient, lookupHelper, tempUploadDir.toString());
        User farmer = new User();
        farmer.setId(1L);
        farmer.setEmail("farmer@example.com");
        farmer.setRole(Role.FARMER);
        farmer.setActive(true);
        when(lookupHelper.requireActiveUser("farmer@example.com")).thenReturn(farmer);
    }

    private byte[] jpegHeader() {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
    }

    private byte[] pngHeader() {
        return new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01};
    }

    private byte[] webpHeader() {
        return new byte[]{'R', 'I', 'F', 'F', 0x24, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P'};
    }

    private RiceDiseasePredictionResponse samplePrediction() {
        return new RiceDiseasePredictionResponse(
                true,
                "Leaf Blast",
                0.93,
                List.of(
                        new DiseaseCandidate("Leaf Blast", 0.93),
                        new DiseaseCandidate("Brown Spot", 0.05),
                        new DiseaseCandidate("Healthy", 0.02)
                ),
                "v1.0.0",
                "Advisory notice"
        );
    }

    @Test
    void predictRiceDisease_acceptsJpgPngAndWebpWithoutPersistingFiles() throws Exception {
        when(aiProviderClient.predictRiceDisease(any(), any(), any())).thenReturn(samplePrediction());

        MockMultipartFile jpg = new MockMultipartFile("file", "leaf.jpg", "image/jpeg", jpegHeader());
        MockMultipartFile jpeg = new MockMultipartFile("file", "leaf.JPEG", "image/jpg", jpegHeader());
        MockMultipartFile png = new MockMultipartFile("file", "leaf.png", "image/png", pngHeader());
        MockMultipartFile webp = new MockMultipartFile("file", "leaf.webp", "image/webp", webpHeader());

        assertEquals("Leaf Blast", service.predictRiceDisease("farmer@example.com", jpg).predictedDisease());
        assertEquals("Leaf Blast", service.predictRiceDisease("farmer@example.com", jpeg).predictedDisease());
        assertEquals("Leaf Blast", service.predictRiceDisease("farmer@example.com", png).predictedDisease());
        assertEquals("Leaf Blast", service.predictRiceDisease("farmer@example.com", webp).predictedDisease());

        verify(aiProviderClient).predictRiceDisease(any(), eq("leaf.jpg"), eq("image/jpeg"));
        verify(aiProviderClient).predictRiceDisease(any(), eq("leaf.png"), eq("image/png"));
        verify(aiProviderClient).predictRiceDisease(any(), eq("leaf.webp"), eq("image/webp"));
        verifyNoInteractions(detectionRepository);
        try (Stream<Path> entries = Files.list(tempUploadDir)) {
            assertTrue(entries.findAny().isEmpty(), "Uploaded image must not be stored on disk");
        }
    }

    @Test
    void predictRiceDisease_rejectsEmptyInvalidExtensionSpoofedContentAndOversizedImage() {
        MockMultipartFile empty = new MockMultipartFile("file", "leaf.jpg", "image/jpeg", new byte[0]);
        assertThrows(BadRequestException.class,
                () -> service.predictRiceDisease("farmer@example.com", empty));

        MockMultipartFile badExt = new MockMultipartFile("file", "leaf.gif", "image/gif", "GIF89a".getBytes(StandardCharsets.US_ASCII));
        assertThrows(BadRequestException.class,
                () -> service.predictRiceDisease("farmer@example.com", badExt));

        MockMultipartFile spoofed = new MockMultipartFile(
                "file", "spoofed.jpg", "image/jpeg", "not-actually-an-image".getBytes(StandardCharsets.UTF_8));
        assertThrows(BadRequestException.class,
                () -> service.predictRiceDisease("farmer@example.com", spoofed));

        byte[] oversized = new byte[5 * 1024 * 1024 + 1];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;
        MockMultipartFile tooBig = new MockMultipartFile("file", "huge.jpg", "image/jpeg", oversized);
        assertThrows(BadRequestException.class,
                () -> service.predictRiceDisease("farmer@example.com", tooBig));

        verifyNoInteractions(aiProviderClient);
    }

    @Test
    void predictRiceDisease_propagatesServiceUnavailableFromProvider() {
        MockMultipartFile jpg = new MockMultipartFile("file", "leaf.jpg", "image/jpeg", jpegHeader());
        when(aiProviderClient.predictRiceDisease(any(), eq("leaf.jpg"), eq("image/jpeg")))
                .thenThrow(new ServiceUnavailableException("Python service down"));

        assertThrows(ServiceUnavailableException.class,
                () -> service.predictRiceDisease("farmer@example.com", jpg));
    }
}
