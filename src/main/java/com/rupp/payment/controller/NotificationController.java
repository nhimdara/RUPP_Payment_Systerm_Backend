package com.rupp.payment.controller;

import com.rupp.payment.dto.response.ApiResponse;
import com.rupp.payment.dto.response.NotificationResponse;
import com.rupp.payment.entity.User;
import com.rupp.payment.service.AuthService;
import com.rupp.payment.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Notifications", description = "Student phone notifications for payments and updates")
public class NotificationController {

    private final NotificationService notificationService;
    private final AuthService authService;

    public NotificationController(NotificationService notificationService, AuthService authService) {
        this.notificationService = notificationService;
        this.authService = authService;
    }

    @GetMapping("/my")
    @PreAuthorize("hasAuthority('ROLE_STUDENT')")
    @Operation(summary = "Get my notifications", description = "Returns all notifications for the logged-in student, newest first.")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getMyNotifications() {
        User currentUser = authService.getCurrentAuthenticatedUser();
        List<NotificationResponse> list = notificationService.getMyNotifications(currentUser);
        return ResponseEntity.ok(ApiResponse.success("Notifications retrieved successfully", list));
    }

    @GetMapping("/my/unread-count")
    @PreAuthorize("hasAuthority('ROLE_STUDENT')")
    @Operation(summary = "Get unread notification count", description = "Returns the count of unread notifications for the logged-in student.")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount() {
        User currentUser = authService.getCurrentAuthenticatedUser();
        long count = notificationService.getUnreadCount(currentUser);
        return ResponseEntity.ok(ApiResponse.success("Unread notification count retrieved", Map.of("unreadCount", count)));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAuthority('ROLE_STUDENT')")
    @Operation(summary = "Mark notification as read", description = "Marks a specific notification as read for the logged-in student.")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(@PathVariable Long id) {
        User currentUser = authService.getCurrentAuthenticatedUser();
        NotificationResponse response = notificationService.markAsRead(currentUser, id);
        return ResponseEntity.ok(ApiResponse.success("Notification marked as read", response));
    }

    @PatchMapping("/read-all")
    @PreAuthorize("hasAuthority('ROLE_STUDENT')")
    @Operation(summary = "Mark all notifications as read", description = "Marks all notifications as read for the logged-in student.")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllAsRead() {
        User currentUser = authService.getCurrentAuthenticatedUser();
        int updated = notificationService.markAllAsRead(currentUser);
        return ResponseEntity.ok(ApiResponse.success("All notifications marked as read", Map.of("updated", updated)));
    }
}
