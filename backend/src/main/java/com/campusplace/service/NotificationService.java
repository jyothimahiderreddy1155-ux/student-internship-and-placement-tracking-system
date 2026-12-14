package com.campusplace.service;

import com.campusplace.domain.entity.*;
import com.campusplace.domain.enums.RoleName;
import com.campusplace.repository.NotificationRepository;
import com.campusplace.repository.StudentRepository;
import com.campusplace.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final EmailService emailService;

    @Transactional
    public Notification notifyUser(User user, String title, String message, String type,
                                   String referenceEntity, Long referenceId) {
        Notification saved = notificationRepository.save(Notification.builder()
                .user(user)
                .title(title)
                .message(message)
                .notificationType(type)
                .referenceEntity(referenceEntity)
                .referenceId(referenceId)
                .isRead(false)
                .build());
        emailService.sendEmailSafe(user.getEmail(), "[CampusPlace] " + title, message);
        return saved;
    }

    @Transactional
    public void notifyRole(RoleName roleName, String title, String message, String type,
                           String referenceEntity, Long referenceId) {
        List<User> users = userRepository.findByRole_Name(roleName);
        for (User u : users) {
            if (Boolean.TRUE.equals(u.getIsActive())) {
                notifyUser(u, title, message, type, referenceEntity, referenceId);
            }
        }
    }

    @Transactional
    public void notifyAnnouncementAudience(Announcement ann) {
        List<User> recipients;
        if (ann.getTargetBranch() != null || ann.getTargetBatch() != null) {
            recipients = studentRepository.findAll().stream()
                    .filter(s -> ann.getTargetBranch() == null || s.getBranch().getId().equals(ann.getTargetBranch().getId()))
                    .filter(s -> ann.getTargetBatch() == null || s.getBatch().getId().equals(ann.getTargetBatch().getId()))
                    .map(Student::getUser)
                    .toList();
        } else if (ann.getTargetRole() != null && !ann.getTargetRole().isBlank()) {
            recipients = userRepository.findByRole_Name(RoleName.valueOf(ann.getTargetRole()));
        } else {
            recipients = userRepository.findAll();
        }
        for (User u : recipients) {
            if (Boolean.TRUE.equals(u.getIsActive())) {
                notifyUser(u, "Announcement: " + ann.getTitle(), ann.getContent(), "ANNOUNCEMENT", "ANNOUNCEMENT", ann.getId());
            }
        }
    }

    @Transactional(readOnly = true)
    public Page<Notification> getUserNotifications(Long userId, Pageable pageable) {
        return notificationRepository.findByUser_IdOrderByCreatedAtDesc(userId, pageable);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUser_IdAndIsReadFalse(userId);
    }

    @Transactional
    public Notification markRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new com.campusplace.exception.ResourceNotFoundException("Notification not found"));
        if (!n.getUser().getId().equals(userId)) {
            throw new com.campusplace.exception.ForbiddenException("Cannot modify another user's notification");
        }
        if (!Boolean.TRUE.equals(n.getIsRead())) {
            n.setIsRead(true);
            n.setReadAt(LocalDateTime.now());
            n = notificationRepository.save(n);
        }
        return n;
    }

    @Transactional
    public int markAllRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUser_IdAndIsReadFalse(userId);
        LocalDateTime now = LocalDateTime.now();
        for (Notification n : unread) {
            n.setIsRead(true);
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
        return unread.size();
    }
}
