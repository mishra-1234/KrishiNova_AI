package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.UpdateUserStatusRequest;
import com.krishinova.backend.dto.response.AdminDashboardResponse;
import com.krishinova.backend.dto.response.AdminUserResponse;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.FarmResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.AdminService;
import com.krishinova.backend.util.FarmerLookupHelper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin endpoints restricted strictly to users authenticated with the ADMIN role.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> getDashboard() {
        AdminDashboardResponse stats = adminService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success("Admin dashboard statistics fetched successfully", stats));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<AdminUserResponse>>> getAllUsers() {
        List<AdminUserResponse> users = adminService.getAllUsers();
        return ResponseEntity.ok(ApiResponse.success("Users fetched successfully", users));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<AdminUserResponse>> getUserById(@PathVariable Long id) {
        AdminUserResponse user = adminService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.success("User fetched successfully", user));
    }

    @PutMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<AdminUserResponse>> updateUserStatus(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        AuthenticatedUser admin = FarmerLookupHelper.requirePrincipal(currentUser);
        AdminUserResponse updated = adminService.updateUserStatus(id, admin.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("User status updated successfully", updated));
    }

    @GetMapping("/farms")
    public ResponseEntity<ApiResponse<PageResponse<FarmResponse>>> getAllFarms(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<FarmResponse> farms = adminService.getAllFarms(page, size);
        return ResponseEntity.ok(ApiResponse.success("Farms fetched successfully", farms));
    }

    @GetMapping("/farms/{id}")
    public ResponseEntity<ApiResponse<FarmResponse>> getFarmById(@PathVariable Long id) {
        FarmResponse farm = adminService.getFarmById(id);
        return ResponseEntity.ok(ApiResponse.success("Farm fetched successfully", farm));
    }
}
