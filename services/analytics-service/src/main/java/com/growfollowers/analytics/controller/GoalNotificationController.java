
package com.growfollowers.analytics.controller;

import com.growfollowers.analytics.dto.GoalNotificationResponse;
import com.growfollowers.analytics.dto.NotificationPreferenceRequest;
import com.growfollowers.analytics.dto.NotificationPreferenceResponse;
import com.growfollowers.analytics.service.GoalNotificationService;
import com.growfollowers.analytics.service.NotificationPreferenceService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class GoalNotificationController {

    private final GoalNotificationService notificationService;
    private final NotificationPreferenceService preferenceService;

    public GoalNotificationController(
            GoalNotificationService notificationService,
            NotificationPreferenceService preferenceService
    ) {
        this.notificationService = notificationService;
        this.preferenceService = preferenceService;
    }

    @GetMapping
    public ResponseEntity<List<GoalNotificationResponse>> getNotifications(
            @AuthenticationPrincipal Long userId
    ) {
        return ResponseEntity.ok(
                notificationService.getUserNotifications(userId)
        );
    }

    @GetMapping("/preferences")
    public ResponseEntity<NotificationPreferenceResponse> getPreferences(
            @AuthenticationPrincipal Long userId
    ) {
        return ResponseEntity.ok(
                preferenceService.getPreferences(userId)
        );
    }

    @PutMapping("/preferences")
    public ResponseEntity<NotificationPreferenceResponse> updatePreferences(
            @AuthenticationPrincipal Long userId,
            @RequestBody NotificationPreferenceRequest request
    ) {
        return ResponseEntity.ok(
                preferenceService.updatePreferences(userId, request)
        );
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<GoalNotificationResponse> markAsRead(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long notificationId
    ) {
        return ResponseEntity.ok(
                notificationService.markAsRead(userId, notificationId)
        );
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Integer> markAllAsRead(
            @AuthenticationPrincipal Long userId
    ) {
        return ResponseEntity.ok(
                notificationService.markAllAsRead(userId)
        );
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> deleteNotification(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long notificationId
    ) {
        notificationService.deleteNotification(userId, notificationId);
        return ResponseEntity.noContent().build();
    }
}
