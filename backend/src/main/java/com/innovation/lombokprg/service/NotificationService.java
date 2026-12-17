package com.innovation.lombokprg.service;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.model.AppNotification;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppNotificationRepository;

@Service
public class NotificationService {

    @Autowired
    private AppNotificationRepository notificationRepository;

    public void notifyUser(User user, String title, String message, String type, Long patientId) {
        if (user == null) {
            return;
        }
        AppNotification notification = new AppNotification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setReadFlag(false);
        notification.setPatientId(patientId);
        notification.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }
}
