package com.krishinova.backend.service;

import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Handles validation, secure storage, retrieval, and deletion of farmer profile photos
 * outside the source code directory.
 */
@Service
public class ProfilePhotoStorageService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final Pattern SAFE_FILENAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]+$");

    private final Path uploadRoot;

    public ProfilePhotoStorageService(
            @Value("${app.storage.profile-photo-upload-dir:./uploads/profile-photos}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public StoredProfilePhoto storePhoto(MultipartFile file) {
        ValidatedImage validated = validateImage(file);
        String uniqueFileName = UUID.randomUUID() + validated.extension();

        try {
            Files.createDirectories(uploadRoot);
            Path target = resolveSafePath(uniqueFileName);
            Files.write(target, validated.bytes());
            return new StoredProfilePhoto(uniqueFileName, validated.canonicalContentType());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store profile photo", ex);
        }
    }

    public Resource loadPhotoAsResource(String storedFileName) {
        Path target = resolveSafePath(storedFileName);
        try {
            Resource resource = new UrlResource(target.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Profile photo not found");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Profile photo not found");
        }
    }

    public void deleteQuietly(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()) {
            return;
        }
        try {
            Path target = resolveSafePath(storedFileName);
            Files.deleteIfExists(target);
        } catch (RuntimeException | IOException ignored) {
            // Do not fail caller if stale file cleanup fails.
        }
    }

    public Path getUploadRoot() {
        return uploadRoot;
    }

    private ValidatedImage validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Profile photo file is required");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Profile photo must not exceed 5 MB");
        }

        String rawContentType = file.getContentType();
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

        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().trim();
        String baseName = Paths.get(originalName).getFileName().toString();
        int dotIdx = baseName.lastIndexOf('.');
        String ext = dotIdx >= 0 ? baseName.substring(dotIdx).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Invalid image file extension. Allowed: .jpg, .jpeg, .png, .webp");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded profile photo");
        }

        if (bytes.length == 0) {
            throw new BadRequestException("Profile photo file cannot be empty");
        }
        if (bytes.length > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Profile photo must not exceed 5 MB");
        }

        String detectedCanonicalMime = detectCanonicalMime(bytes);
        if (detectedCanonicalMime == null || !matchesFormat(detectedCanonicalMime, normalizedType, ext)) {
            throw new BadRequestException("Uploaded file content does not match a valid JPG, JPEG, PNG, or WEBP image");
        }

        return new ValidatedImage(bytes, ext, detectedCanonicalMime);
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

    private Path resolveSafePath(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()
                || storedFileName.contains("/")
                || storedFileName.contains("\\")
                || storedFileName.contains("..")
                || !SAFE_FILENAME_PATTERN.matcher(storedFileName).matches()) {
            throw new BadRequestException("Invalid profile photo path");
        }
        Path target = uploadRoot.resolve(storedFileName).normalize();
        if (!target.startsWith(uploadRoot) || target.getParent() == null || !target.getParent().equals(uploadRoot)) {
            throw new BadRequestException("Invalid profile photo path");
        }
        return target;
    }

    private record ValidatedImage(byte[] bytes, String extension, String canonicalContentType) {
    }

    public record StoredProfilePhoto(String fileName, String contentType) {
    }
}
