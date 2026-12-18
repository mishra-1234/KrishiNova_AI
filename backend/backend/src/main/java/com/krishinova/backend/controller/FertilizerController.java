package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.FertilizerRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.FertilizerResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.FertilizerService;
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
@RequestMapping("/api/fertilizer")
@PreAuthorize("hasRole('FARMER')")
public class FertilizerController {

    private final FertilizerService fertilizerService;

    public FertilizerController(FertilizerService fertilizerService) {
        this.fertilizerService = fertilizerService;
    }

    @PostMapping("/recommend")
    public ResponseEntity<ApiResponse<FertilizerResponse>> recommend(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody FertilizerRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Fertilizer recommendation generated successfully",
                        fertilizerService.recommend(email, request)));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<PageResponse<FertilizerResponse>>> getHistory(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Fertilizer recommendation history fetched successfully",
                fertilizerService.getHistory(email, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FertilizerResponse>> getById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Fertilizer recommendation fetched successfully",
                fertilizerService.getById(email, id)));
    }
}
