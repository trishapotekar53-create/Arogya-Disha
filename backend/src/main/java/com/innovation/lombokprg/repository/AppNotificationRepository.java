package com.innovation.lombokprg.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.innovation.lombokprg.model.AppNotification;
import com.innovation.lombokprg.model.User;

@Repository
public interface AppNotificationRepository extends JpaRepository<AppNotification, Long> {

    List<AppNotification> findByUserOrderByCreatedAtDesc(User user);

    long countByUserAndReadFlagFalse(User user);
}
