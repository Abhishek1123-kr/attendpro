package com.attendpro.service;

import com.attendpro.dto.AdminDtos.NotificationResponse;
import com.attendpro.entity.Enums.NotificationCategory;
import com.attendpro.entity.Notification;
import com.attendpro.entity.User;
import com.attendpro.exception.ApiException;
import com.attendpro.repository.AttendanceRepositories.NotificationRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void send(User user, String title, String message, NotificationCategory category, String refType, Long refId) {
        if (user == null) return;
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setCategory(category);
        n.setReferenceType(refType);
        n.setReferenceId(refId);
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listForUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(n -> new NotificationResponse(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.getCategory().name(),
                n.getReferenceType(),
                n.getReferenceId(),
                n.isRead(),
                n.getCreatedAt()
            ))
            .toList();
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
            .orElseThrow(() -> ApiException.notFound("NOTIFICATION_NOT_FOUND", "Notification not found"));
        if (!n.getUser().getId().equals(userId)) {
            throw ApiException.forbidden("FORBIDDEN", "Cannot access another user's notification");
        }
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(Instant.now());
            notificationRepository.save(n);
        }
        return new NotificationResponse(
            n.getId(), n.getTitle(), n.getMessage(), n.getCategory().name(),
            n.getReferenceType(), n.getReferenceId(), n.isRead(), n.getCreatedAt()
        );
    }
}
