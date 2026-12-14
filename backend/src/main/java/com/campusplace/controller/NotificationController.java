package com.campusplace.controller;

import com.campusplace.domain.entity.Notification;
import com.campusplace.security.UserPrincipal;
import com.campusplace.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<Page<Notification>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(notificationService.getUserNotifications(actor.getId(), PageRequest.of(page, size)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(actor.getId())));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Notification> markRead(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(notificationService.markRead(id, actor.getId()));
    }

    @PostMapping("/mark-all-read")
    public ResponseEntity<Map<String, Integer>> markAllRead(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(Map.of("markedRead", notificationService.markAllRead(actor.getId())));
    }
}
