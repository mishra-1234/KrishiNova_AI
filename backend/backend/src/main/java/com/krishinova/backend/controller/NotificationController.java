package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.NotificationResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.NotificationService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> getMyNotifications(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Notifications fetched successfully",
                notificationService.getMyNotifications(email, page, size)));
    }

    @GetMapping("/unread")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getUnreadNotifications(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Unread notifications fetched successfully",
                notificationService.getUnreadNotifications(email)));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Notification marked as read",
                notificationService.markAsRead(email, id)));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllAsRead(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        int updated = notificationService.markAllAsRead(email);
        return ResponseEntity.ok(ApiResponse.success("All notifications marked as read",
                Map.of("updatedCount", updated)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        notificationService.deleteNotification(email, id);
        return ResponseEntity.ok(ApiResponse.success("Notification deleted successfully", null));
    }
}
