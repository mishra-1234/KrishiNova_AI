package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.UpdateFarmerProfileRequest;
import com.krishinova.backend.dto.response.FarmerProfileResponse;
import com.krishinova.backend.dto.response.UserResponse;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.exception.AccountInactiveException;
import com.krishinova.backend.exception.DuplicateResourceException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.service.FarmerService;
import com.krishinova.backend.service.ProfilePhotoStorageService;
import com.krishinova.backend.util.EmailValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FarmerServiceImpl implements FarmerService {

    private static final Logger log = LoggerFactory.getLogger(FarmerServiceImpl.class);

    private final UserRepository userRepository;
    private final ProfilePhotoStorageService photoStorageService;

    @Autowired
    public FarmerServiceImpl(
            UserRepository userRepository,
            ProfilePhotoStorageService photoStorageService) {
        this.userRepository = userRepository;
        this.photoStorageService = photoStorageService != null
                ? photoStorageService
                : new ProfilePhotoStorageService("./uploads/profile-photos");
    }

    public FarmerServiceImpl(UserRepository userRepository) {
        this(userRepository, new ProfilePhotoStorageService("./uploads/profile-photos"));
    }

    @Override
    @Transactional(readOnly = true)
    public FarmerProfileResponse getProfile(String email) {
        String normalizedEmail = EmailValidator.normalizeAndValidate(email);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccountInactiveException("Account is inactive. Please contact administrator.");
        }

        return new FarmerProfileResponse(
                true,
                "Farmer profile fetched successfully",
                UserResponse.fromEntity(user)
        );
    }

    @Override
    @Transactional
    public FarmerProfileResponse updateProfile(String email, UpdateFarmerProfileRequest request) {
        String normalizedEmail = EmailValidator.normalizeAndValidate(email);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccountInactiveException("Account is inactive. Please contact administrator.");
        }

        String normalizedPhone = request.getPhone().trim();
        if (userRepository.existsByPhoneAndIdNot(normalizedPhone, user.getId())) {
            throw new DuplicateResourceException("Phone number already registered");
        }

        user.setFullName(request.getFullName().trim());
        user.setPhone(normalizedPhone);
        user.setState(request.getState().trim());
        user.setDistrict(request.getDistrict().trim());
        user.setVillage(request.getVillage().trim());

        User updatedUser = userRepository.save(user);
        log.info("Updated farmer profile for id={} and email={}", updatedUser.getId(), updatedUser.getEmail());

        return new FarmerProfileResponse(
                true,
                "Farmer profile updated successfully",
                UserResponse.fromEntity(updatedUser)
        );
    }

    @Override
    @Transactional
    public FarmerProfileResponse updateProfilePhoto(String email, MultipartFile photo) {
        User user = requireActiveFarmer(email);

        ProfilePhotoStorageService.StoredProfilePhoto stored = photoStorageService.storePhoto(photo);
        String previousFile = user.getProfilePhotoFile();

        user.setProfilePhotoFile(stored.fileName());
        user.setProfilePhotoContentType(stored.contentType());

        User updatedUser;
        try {
            updatedUser = userRepository.save(user);
        } catch (RuntimeException ex) {
            photoStorageService.deleteQuietly(stored.fileName());
            throw ex;
        }

        if (previousFile != null && !previousFile.equals(stored.fileName())) {
            photoStorageService.deleteQuietly(previousFile);
        }

        log.info("Updated farmer profile photo for id={}", updatedUser.getId());
        return new FarmerProfileResponse(
                true,
                "Profile photo updated successfully",
                UserResponse.fromEntity(updatedUser)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public LoadedProfilePhoto getProfilePhoto(String email) {
        User user = requireActiveFarmer(email);
        String storedFile = user.getProfilePhotoFile();
        if (storedFile == null || storedFile.isBlank()) {
            throw new ResourceNotFoundException("Profile photo not found");
        }

        Resource resource = photoStorageService.loadPhotoAsResource(storedFile);
        MediaType mediaType = MediaType.IMAGE_JPEG;
        if (user.getProfilePhotoContentType() != null && !user.getProfilePhotoContentType().isBlank()) {
            mediaType = MediaType.parseMediaType(user.getProfilePhotoContentType());
        }
        return new LoadedProfilePhoto(resource, mediaType);
    }

    @Override
    @Transactional
    public FarmerProfileResponse removeProfilePhoto(String email) {
        User user = requireActiveFarmer(email);
        String previousFile = user.getProfilePhotoFile();

        user.setProfilePhotoFile(null);
        user.setProfilePhotoContentType(null);
        User updatedUser = userRepository.save(user);

        photoStorageService.deleteQuietly(previousFile);
        log.info("Removed farmer profile photo for id={}", updatedUser.getId());

        return new FarmerProfileResponse(
                true,
                "Profile photo removed successfully",
                UserResponse.fromEntity(updatedUser)
        );
    }

    private User requireActiveFarmer(String email) {
        String normalizedEmail = EmailValidator.normalizeAndValidate(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccountInactiveException("Account is inactive. Please contact administrator.");
        }
        return user;
    }
}
