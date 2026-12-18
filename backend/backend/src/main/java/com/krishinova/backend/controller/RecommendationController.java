package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.CropRecommendationRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.CropRecommendationResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.CropRecommendationService;
import com.krishinova.backend.util.FarmerLookupHelper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recommendations")
@PreAuthorize("hasRole('FARMER')")
public class RecommendationController {

    private final CropRecommendationService recommendationService;

    public RecommendationController(CropRecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @PostMapping("/crop")
    public ResponseEntity<ApiResponse<CropRecommendationResponse>> recommendCrops(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CropRecommendationRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        CropRecommendationResponse response = recommendationService.recommendCrops(email, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Crop recommendation generated successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CropRecommendationResponse>>> getMyRecommendations(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Crop recommendations fetched successfully",
                recommendationService.getMyRecommendations(email, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CropRecommendationResponse>> getRecommendationById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Crop recommendation fetched successfully",
                recommendationService.getRecommendationById(email, id)));
    }
}
