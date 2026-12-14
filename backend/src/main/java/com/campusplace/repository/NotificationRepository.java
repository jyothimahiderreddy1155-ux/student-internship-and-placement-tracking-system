package com.campusplace.repository;

import com.campusplace.domain.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByUser_IdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    List<Notification> findByUser_IdAndIsReadFalse(Long userId);
    long countByUser_IdAndIsReadFalse(Long userId);
}
