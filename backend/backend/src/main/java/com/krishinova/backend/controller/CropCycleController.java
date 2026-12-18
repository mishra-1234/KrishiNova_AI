package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.CropCycleRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.CropCycleResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.CropService;
import com.krishinova.backend.util.FarmerLookupHelper;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/crop-cycles")
@PreAuthorize("hasRole('FARMER')")
public class CropCycleController {

    private final CropService cropService;

    public CropCycleController(CropService cropService) {
        this.cropService = cropService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CropCycleResponse>> createCropCycle(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CropCycleRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        CropCycleResponse created = cropService.createCropCycle(email, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Crop cycle created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CropCycleResponse>>> getMyCropCycles(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Crop cycles fetched successfully",
                cropService.getMyCropCycles(email, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CropCycleResponse>> getCropCycleById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Crop cycle fetched successfully",
                cropService.getCropCycleById(email, id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CropCycleResponse>> updateCropCycle(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody CropCycleRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Crop cycle updated successfully",
                cropService.updateCropCycle(email, id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCropCycle(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        cropService.deleteCropCycle(email, id);
        return ResponseEntity.ok(ApiResponse.success("Crop cycle deleted successfully", null));
    }
}
