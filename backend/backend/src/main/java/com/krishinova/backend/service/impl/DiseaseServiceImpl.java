package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.DiseaseDetectionResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse;
import com.krishinova.backend.entity.DiseaseDetection;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.DiseaseDetectionRepository;
import com.krishinova.backend.service.DiseaseService;
import com.krishinova.backend.service.provider.AiProviderClient;
import com.krishinova.backend.service.provider.AiProviderClient.DiseaseDetectionAiResult;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class DiseaseServiceImpl implements DiseaseService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp");

    private final DiseaseDetectionRepository detectionRepository;
    private final AiProviderClient aiProviderClient;
    private final FarmerLookupHelper lookupHelper;
    private final Path uploadRoot;

    public DiseaseServiceImpl(
            DiseaseDetectionRepository detectionRepository,
            AiProviderClient aiProviderClient,
            FarmerLookupHelper lookupHelper,
            @Value("${app.storage.disease-upload-dir:./uploads/disease}") String uploadDir) {
        this.detectionRepository = detectionRepository;
        this.aiProviderClient = aiProviderClient;
        this.lookupHelper = lookupHelper;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    @Transactional
    public DiseaseDetectionResponse detectDisease(String email, MultipartFile image, Long farmId, String cropName) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = farmId != null ? lookupHelper.requireOwnedFarm(farmId, farmer.getId()) : null;

        String extension = validateImage(image);
        String safeOriginalName = sanitizeFilename(image.getOriginalFilename());
        Path storedPath = storeFileSafely(image, extension);

        DiseaseDetectionAiResult aiResult;
        try {
            aiResult = aiProviderClient.detectDisease(storedPath, cropName);
        } catch (RuntimeException ex) {
            deleteQuietly(storedPath);
            throw ex;
        }

        DiseaseDetection detection = new DiseaseDetection();
        detection.setFarmer(farmer);
        detection.setFarm(farm);
        detection.setCropName(cropName != null && !cropName.isBlank() ? cropName.trim() : null);
        detection.setOriginalFileName(safeOriginalName);
        detection.setStoredFilePath(storedPath.toString());
        detection.setDiseaseName(aiResult.diseaseName());
        detection.setConfidence(aiResult.confidence());
        detection.setSymptoms(aiResult.symptoms());
        detection.setSeverity(aiResult.severity());
        detection.setTreatmentRecommendations(aiResult.treatmentRecommendations());

        return DiseaseDetectionResponse.fromEntity(detectionRepository.save(detection));
    }

    @Override
    @Transactional(readOnly = true)
    public RiceDiseasePredictionResponse predictRiceDisease(String email, MultipartFile file) {
        lookupHelper.requireActiveUser(email);
        ValidatedRiceImage validated = validateAndReadRiceImage(file);
        return aiProviderClient.predictRiceDisease(
                validated.bytes(),
                validated.fileName(),
                validated.canonicalContentType()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DiseaseDetectionResponse> getHistory(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<DiseaseDetectionResponse> mapped = detectionRepository
                .findByFarmerIdOrderByDetectedAtDesc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(DiseaseDetectionResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public DiseaseDetectionResponse getDetectionById(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        DiseaseDetection entity = detectionRepository.findByIdAndFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Disease detection record not found"));
        return DiseaseDetectionResponse.fromEntity(entity);
    }

    private String validateImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new BadRequestException("Image file is required");
        }
        if (image.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Image file size must not exceed 5 MB");
        }
        String contentType = image.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Unsupported image type. Allowed types: JPEG, PNG, WEBP");
        }
        String original = image.getOriginalFilename() == null ? "" : image.getOriginalFilename().trim();
        int dotIdx = original.lastIndexOf('.');
        String ext = dotIdx >= 0 ? original.substring(dotIdx).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Invalid image file extension. Allowed: .jpg, .jpeg, .png, .webp");
        }
        return ext;
    }

    private Path storeFileSafely(MultipartFile image, String extension) {
        try {
            Files.createDirectories(uploadRoot);
            String generatedName = UUID.randomUUID() + extension;
            Path target = uploadRoot.resolve(generatedName).normalize();
            if (!target.startsWith(uploadRoot)) {
                throw new BadRequestException("Invalid file storage path");
            }
            image.transferTo(target);
            return target;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded crop image", ex);
        }
    }

    private String sanitizeFilename(String original) {
        if (original == null || original.isBlank()) {
            return "upload";
        }
        return Paths.get(original).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private ValidatedRiceImage validateAndReadRiceImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new BadRequestException("Rice leaf image file is required");
        }
        if (image.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Image file size must not exceed 5 MB");
        }

        String rawContentType = image.getContentType();
        if (rawContentType == null) {
            throw new BadRequestException("Unsupported image type. Allowed types: JPG, JPEG, PNG, WEBP");
        }
        String normalizedType = rawContentType.toLowerCase(Locale.ROOT).trim();
        int paramIdx = normalizedType.indexOf(';');
        if (paramIdx >= 0) {
            normalizedType = normalizedType.substring(0, paramIdx).trim();
        }
        if (!ALLOWED_CONTENT_TYPES.contains(normalizedType)) {
            throw new BadRequestException("Unsupported image type. Allowed types: JPG, JPEG, PNG, WEBP");
        }

        String safeFileName = sanitizeFilename(image.getOriginalFilename());
        int dotIdx = safeFileName.lastIndexOf('.');
        String ext = dotIdx >= 0 ? safeFileName.substring(dotIdx).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Invalid image file extension. Allowed: .jpg, .jpeg, .png, .webp");
        }

        byte[] bytes;
        try {
            bytes = image.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded rice leaf image");
        }

        if (bytes.length == 0) {
            throw new BadRequestException("Rice leaf image file cannot be empty");
        }
        if (bytes.length > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Image file size must not exceed 5 MB");
        }

        String detectedCanonicalMime = detectCanonicalMime(bytes);
        if (detectedCanonicalMime == null || !matchesFormat(detectedCanonicalMime, normalizedType, ext)) {
            throw new BadRequestException("Uploaded file content does not match a valid JPG, JPEG, PNG, or WEBP image");
        }

        return new ValidatedRiceImage(bytes, safeFileName, detectedCanonicalMime);
    }

    private String detectCanonicalMime(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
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
            return "image/png";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private boolean matchesFormat(String canonicalMime, String declaredMime, String ext) {
        return switch (canonicalMime) {
            case "image/jpeg" -> ("image/jpeg".equals(declaredMime) || "image/jpg".equals(declaredMime))
                    && (".jpg".equals(ext) || ".jpeg".equals(ext));
            case "image/png" -> "image/png".equals(declaredMime) && ".png".equals(ext);
            case "image/webp" -> "image/webp".equals(declaredMime) && ".webp".equals(ext);
            default -> false;
        };
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private record ValidatedRiceImage(byte[] bytes, String fileName, String canonicalContentType) {
    }
}
