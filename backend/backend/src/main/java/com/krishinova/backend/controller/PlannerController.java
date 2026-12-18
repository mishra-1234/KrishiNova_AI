package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.FarmActivityRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.FarmActivityResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.PlannerService;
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
@RequestMapping("/api/planner/activities")
@PreAuthorize("hasRole('FARMER')")
public class PlannerController {

    private final PlannerService plannerService;

    public PlannerController(PlannerService plannerService) {
        this.plannerService = plannerService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FarmActivityResponse>> createActivity(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody FarmActivityRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Activity created successfully",
                        plannerService.createActivity(email, request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<FarmActivityResponse>>> getMyActivities(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Activities fetched successfully",
                plannerService.getMyActivities(email, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FarmActivityResponse>> getActivityById(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Activity fetched successfully",
                plannerService.getActivityById(email, id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<FarmActivityResponse>> updateActivity(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody FarmActivityRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Activity updated successfully",
                plannerService.updateActivity(email, id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteActivity(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        plannerService.deleteActivity(email, id);
        return ResponseEntity.ok(ApiResponse.success("Activity deleted successfully", null));
    }
}
