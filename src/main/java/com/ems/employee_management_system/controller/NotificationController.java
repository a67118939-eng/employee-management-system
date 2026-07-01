package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.entity.Notification;
import com.ems.employee_management_system.service.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<Notification> getMyNotifications(Principal principal) {
        return notificationService.getMyNotifications(principal.getName());
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public Notification markAsRead(@PathVariable Long id) {
        return notificationService.markAsRead(id);
    }
}