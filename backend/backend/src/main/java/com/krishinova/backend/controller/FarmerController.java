package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.UpdateFarmerProfileRequest;
import com.krishinova.backend.dto.response.FarmerProfileResponse;
import com.krishinova.backend.exception.InvalidCredentialsException;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.FarmerService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Farmer profile endpoints protected by JWT Bearer authentication and FARMER role.
 */
@RestController
@RequestMapping("/api/farmer")
@PreAuthorize("hasRole('FARMER')")
public class FarmerController {

    private final FarmerService farmerService;

    public FarmerController(FarmerService farmerService) {
        this.farmerService = farmerService;
    }

    @GetMapping("/profile")
    public ResponseEntity<FarmerProfileResponse> getProfile(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new InvalidCredentialsException("Authentication required");
        }
        return ResponseEntity.ok(farmerService.getProfile(currentUser.getEmail()));
    }

    @PutMapping("/profile")
    public ResponseEntity<FarmerProfileResponse> updateProfile(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateFarmerProfileRequest request) {
        if (currentUser == null) {
            throw new InvalidCredentialsException("Authentication required");
        }
        return ResponseEntity.ok(farmerService.updateProfile(currentUser.getEmail(), request));
    }

    @PostMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FarmerProfileResponse> uploadProfilePhoto(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestPart("photo") MultipartFile photo) {
        if (currentUser == null) {
            throw new InvalidCredentialsException("Authentication required");
        }
        return ResponseEntity.ok(farmerService.updateProfilePhoto(currentUser.getEmail(), photo));
    }

    @PutMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FarmerProfileResponse> replaceProfilePhoto(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestPart("photo") MultipartFile photo) {
        if (currentUser == null) {
            throw new InvalidCredentialsException("Authentication required");
        }
        return ResponseEntity.ok(farmerService.updateProfilePhoto(currentUser.getEmail(), photo));
    }

    @GetMapping("/profile/photo")
    public ResponseEntity<Resource> getProfilePhoto(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new InvalidCredentialsException("Authentication required");
        }
        FarmerService.LoadedProfilePhoto loaded = farmerService.getProfilePhoto(currentUser.getEmail());
        return ResponseEntity.ok()
                .contentType(loaded.mediaType())
                .cacheControl(CacheControl.noStore())
                .body(loaded.resource());
    }

    @DeleteMapping("/profile/photo")
    public ResponseEntity<FarmerProfileResponse> removeProfilePhoto(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new InvalidCredentialsException("Authentication required");
        }
        return ResponseEntity.ok(farmerService.removeProfilePhoto(currentUser.getEmail()));
    }
}
