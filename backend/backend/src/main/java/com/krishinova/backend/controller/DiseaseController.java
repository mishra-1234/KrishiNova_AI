package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.DiseaseDetectionResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.DiseaseService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/disease")
@PreAuthorize("hasRole('FARMER')")
public class DiseaseController {

    private final DiseaseService diseaseService;

    public DiseaseController(DiseaseService diseaseService) {
        this.diseaseService = diseaseService;
    }

    @PostMapping(value = "/rice/predict", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<RiceDiseasePredictionResponse>> predictRiceDisease(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestPart("file") MultipartFile file) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        RiceDiseasePredictionResponse result = diseaseService.predictRiceDisease(email, file);
        return ResponseEntity.ok(
                ApiResponse.success("Rice leaf disease prediction completed successfully", result));
    }

    @PostMapping(value = "/detect", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DiseaseDetectionResponse>> detectDisease(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestPart("image") MultipartFile image,
            @RequestParam(required = false) Long farmId,
            @RequestParam(required = false) String cropName) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        DiseaseDetectionResponse result = diseaseService.detectDisease(email, image, farmId, cropName);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Crop disease detection completed successfully", result));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<PageResponse<DiseaseDetectionResponse>>> getHistory(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Disease detection history fetched successfully",
                diseaseService.getHistory(email, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DiseaseDetectionResponse>> getDetectionById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Disease detection record fetched successfully",
                diseaseService.getDetectionById(email, id)));
    }
}
