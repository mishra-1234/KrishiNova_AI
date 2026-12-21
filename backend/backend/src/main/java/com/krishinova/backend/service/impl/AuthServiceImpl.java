package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.LoginRequest;
import com.krishinova.backend.dto.request.RegisterRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.AuthResponse;
import com.krishinova.backend.dto.response.LoginData;
import com.krishinova.backend.dto.response.UserResponse;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.AccountInactiveException;
import com.krishinova.backend.exception.DuplicateResourceException;
import com.krishinova.backend.exception.InvalidCredentialsException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.PasswordMigrationHelper;
import com.krishinova.backend.security.PasswordMigrationHelper.VerificationResult;
import com.krishinova.backend.service.AuthService;
import com.krishinova.backend.service.ProfilePhotoStorageService;
import com.krishinova.backend.util.EmailValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final ProfilePhotoStorageService photoStorageService;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public AuthServiceImpl(
            UserRepository userRepository,
            JwtService jwtService,
            ProfilePhotoStorageService photoStorageService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.photoStorageService = photoStorageService != null
                ? photoStorageService
                : new ProfilePhotoStorageService("./uploads/profile-photos");
        this.passwordEncoder = passwordEncoder != null
                ? passwordEncoder
                : new BCryptPasswordEncoder();
    }

    public AuthServiceImpl(
            UserRepository userRepository,
            JwtService jwtService,
            ProfilePhotoStorageService photoStorageService) {
        this(userRepository, jwtService, photoStorageService, new BCryptPasswordEncoder());
    }

    public AuthServiceImpl(UserRepository userRepository, JwtService jwtService) {
        this(userRepository, jwtService, new ProfilePhotoStorageService("./uploads/profile-photos"),
                new BCryptPasswordEncoder());
    }

    @Override
    @Transactional
    public AuthResponse registerFarmer(RegisterRequest request) {
        return registerFarmer(request, null);
    }

    @Override
    @Transactional
    public AuthResponse registerFarmer(RegisterRequest request, MultipartFile photo) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        String normalizedPhone = request.getPhone().trim();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("Email already registered");
        }

        if (userRepository.existsByPhone(normalizedPhone)) {
            throw new DuplicateResourceException("Phone number already registered");
        }

        ProfilePhotoStorageService.StoredProfilePhoto storedPhoto = null;
        boolean hasPhotoPart = photo != null
                && (!photo.isEmpty() || (photo.getOriginalFilename() != null && !photo.getOriginalFilename().isBlank()));
        if (hasPhotoPart) {
            storedPhoto = photoStorageService.storePhoto(photo);
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(normalizedPhone);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setState(request.getState().trim());
        user.setDistrict(request.getDistrict().trim());
        user.setVillage(request.getVillage().trim());
        // Always enforce FARMER role on public registration; never allow self-assigned ADMIN.
        user.setRole(Role.FARMER);
        user.setActive(true);
        if (storedPhoto != null) {
            user.setProfilePhotoFile(storedPhoto.fileName());
            user.setProfilePhotoContentType(storedPhoto.contentType());
        }

        try {
            User savedUser = userRepository.save(user);
            log.info("Registered new farmer account with id={} and email={}", savedUser.getId(), savedUser.getEmail());

            return new AuthResponse(
                    true,
                    "Registration successful",
                    UserResponse.fromEntity(savedUser)
            );
        } catch (RuntimeException ex) {
            if (storedPhoto != null) {
                photoStorageService.deleteQuietly(storedPhoto.fileName());
            }
            throw ex;
        }
    }

    @Override
    @Transactional
    public ApiResponse<LoginData> loginFarmer(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        VerificationResult verification = PasswordMigrationHelper.verify(
                request.getPassword(), user.getPassword(), passwordEncoder);
        if (!verification.matched()) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccountInactiveException("Account is inactive. Please contact administrator.");
        }

        if (verification.needsHashUpgrade()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            userRepository.save(user);
            log.info("Upgraded legacy password hash to BCrypt for userId={}", user.getId());
        }

        String accessToken = jwtService.generateToken(user);
        log.info("User logged in successfully with id={} and role={}", user.getId(), user.getRole());

        LoginData loginData = new LoginData(
                accessToken,
                "Bearer",
                jwtService.getExpirationSeconds(),
                UserResponse.fromEntity(user)
        );

        return ApiResponse.success("Login successful", loginData);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse getProfileByEmail(String email) {
        String normalizedEmail = EmailValidator.normalizeAndValidate(email);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return new AuthResponse(
                true,
                "Profile fetched successfully",
                UserResponse.fromEntity(user)
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
