package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.SoilRecordRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.dto.response.SoilRecordResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.SoilService;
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

import java.util.List;

@RestController
@RequestMapping("/api/soil")
@PreAuthorize("hasRole('FARMER')")
public class SoilController {

    private final SoilService soilService;

    public SoilController(SoilService soilService) {
        this.soilService = soilService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SoilRecordResponse>> createSoilRecord(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody SoilRecordRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        SoilRecordResponse created = soilService.createSoilRecord(email, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Soil record created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<SoilRecordResponse>>> getMySoilRecords(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Soil records fetched successfully",
                soilService.getMySoilRecords(email, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SoilRecordResponse>> getSoilRecordById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Soil record fetched successfully",
                soilService.getSoilRecordById(email, id)));
    }

    @GetMapping("/farm/{farmId}")
    public ResponseEntity<ApiResponse<List<SoilRecordResponse>>> getSoilRecordsByFarm(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long farmId) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Farm soil records fetched successfully",
                soilService.getSoilRecordsByFarm(email, farmId)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SoilRecordResponse>> updateSoilRecord(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody SoilRecordRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Soil record updated successfully",
                soilService.updateSoilRecord(email, id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSoilRecord(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        soilService.deleteSoilRecord(email, id);
        return ResponseEntity.ok(ApiResponse.success("Soil record deleted successfully", null));
    }
}
