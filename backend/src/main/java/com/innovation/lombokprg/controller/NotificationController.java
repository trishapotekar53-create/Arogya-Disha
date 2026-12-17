package com.innovation.lombokprg.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.innovation.lombokprg.model.AppNotification;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppNotificationRepository;
import com.innovation.lombokprg.service.CurrentUserService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final AppNotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;

    public NotificationController(
            AppNotificationRepository notificationRepository,
            CurrentUserService currentUserService) {
        this.notificationRepository = notificationRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMyNotifications() {
        User user = currentUserService.requireUser();

        return notificationRepository
                .findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/unread-count")
    @Transactional(readOnly = true)
    public long unreadCount() {
        User user = currentUserService.requireUser();

        return notificationRepository
                .countByUserAndReadFlagFalse(user);
    }

    @PutMapping("/{id}/read")
    @Transactional
    public Map<String, Object> markAsRead(@PathVariable Long id) {
        User user = currentUserService.requireUser();

        AppNotification notification = notificationRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found."));

        if (notification.getUser() == null
                || notification.getUser().getId() == null
                || !notification.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access this notification.");
        }

        notification.setReadFlag(true);

        AppNotification saved =
                notificationRepository.saveAndFlush(notification);

        return toResponse(saved);
    }

    private Map<String, Object> toResponse(AppNotification notification) {
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("id", notification.getId());
        response.put("title", notification.getTitle());
        response.put("message", notification.getMessage());
        response.put("type", notification.getType());
        response.put("readFlag", notification.isReadFlag());
        response.put("patientId", notification.getPatientId());
        response.put("createdAt", notification.getCreatedAt());

        return response;
    }
}