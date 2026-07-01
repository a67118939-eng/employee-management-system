package com.ems.employee_management_system.service;

import com.ems.employee_management_system.entity.Notification;
import com.ems.employee_management_system.repository.NotificationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public Notification notify(String recipient,
                               String title,
                               String message) {

        return notify(
                recipient,
                title,
                message,
                "GENERAL",
                null,
                null
        );
    }

    public Notification notify(String recipient,
                               String title,
                               String message,
                               String notificationType,
                               String targetPage,
                               String targetId) {

        Notification notification = new Notification();

        notification.setRecipient(recipient);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);
        notification.setNotificationType(notificationType);
        notification.setTargetPage(targetPage);
        notification.setTargetId(targetId);

        return notificationRepository.save(notification);
    }

    public List<Notification> getMyNotifications(String username) {
        return notificationRepository.findByRecipientOrderByTimestampDesc(username);
    }

    public Notification markAsRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        notification.setRead(true);

        return notificationRepository.save(notification);
    }
}