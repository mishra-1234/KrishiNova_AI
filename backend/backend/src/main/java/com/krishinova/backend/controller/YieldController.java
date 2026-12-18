package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.YieldPredictionRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.dto.response.YieldPredictionResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.YieldPredictionService;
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
@RequestMapping("/api/yield")
@PreAuthorize("hasRole('FARMER')")
public class YieldController {

    private final YieldPredictionService yieldPredictionService;

    public YieldController(YieldPredictionService yieldPredictionService) {
        this.yieldPredictionService = yieldPredictionService;
    }

    @PostMapping("/predict")
    public ResponseEntity<ApiResponse<YieldPredictionResponse>> predictYield(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody YieldPredictionRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        YieldPredictionResponse response = yieldPredictionService.predictYield(email, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Yield prediction generated successfully", response));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<PageResponse<YieldPredictionResponse>>> getHistory(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Yield prediction history fetched successfully",
                yieldPredictionService.getHistory(email, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<YieldPredictionResponse>> getPredictionById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Yield prediction fetched successfully",
                yieldPredictionService.getPredictionById(email, id)));
    }
}
