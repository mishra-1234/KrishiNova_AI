package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.FarmRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.FarmResponse;
import com.krishinova.backend.exception.InvalidCredentialsException;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.FarmService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Farm management endpoints protected by JWT Bearer authentication and FARMER role.
 */
@RestController
@RequestMapping("/api/farms")
@PreAuthorize("hasRole('FARMER')")
public class FarmController {

    private final FarmService farmService;

    public FarmController(FarmService farmService) {
        this.farmService = farmService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FarmResponse>> createFarm(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody FarmRequest request) {
        String email = requireEmail(currentUser);
        FarmResponse farm = farmService.createFarm(email, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Farm created successfully", farm));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<FarmResponse>>> getMyFarms(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        String email = requireEmail(currentUser);
        List<FarmResponse> farms = farmService.getMyFarms(email);
        return ResponseEntity.ok(ApiResponse.success("Farms fetched successfully", farms));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FarmResponse>> getFarmById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = requireEmail(currentUser);
        FarmResponse farm = farmService.getFarmById(email, id);
        return ResponseEntity.ok(ApiResponse.success("Farm fetched successfully", farm));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<FarmResponse>> updateFarm(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody FarmRequest request) {
        String email = requireEmail(currentUser);
        FarmResponse farm = farmService.updateFarm(email, id, request);
        return ResponseEntity.ok(ApiResponse.success("Farm updated successfully", farm));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteFarm(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = requireEmail(currentUser);
        farmService.deleteFarm(email, id);
        return ResponseEntity.ok(ApiResponse.success("Farm deleted successfully", null));
    }

    private String requireEmail(AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new InvalidCredentialsException("Authentication required");
        }
        return currentUser.getEmail();
    }
}
