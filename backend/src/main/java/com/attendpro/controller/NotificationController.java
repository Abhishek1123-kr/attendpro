package com.attendpro.controller;

import com.attendpro.dto.AdminDtos.NotificationResponse;
import com.attendpro.security.UserPrincipal;
import com.attendpro.service.NotificationService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(notificationService.listForUser(principal.getUserId()));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markRead(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(notificationService.markRead(principal.getUserId(), id));
    }
}
