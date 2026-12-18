package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.NotificationResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.Notification;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.NotificationRepository;
import com.krishinova.backend.service.NotificationService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository repository;
    private final FarmerLookupHelper lookupHelper;

    public NotificationServiceImpl(NotificationRepository repository, FarmerLookupHelper lookupHelper) {
        this.repository = repository;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getMyNotifications(String email, int page, int size) {
        User user = lookupHelper.requireActiveUser(email);
        Page<NotificationResponse> mapped = repository
                .findByUserIdOrderByCreatedAtDesc(user.getId(), FarmerLookupHelper.safePage(page, size))
                .map(NotificationResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getUnreadNotifications(String email) {
        User user = lookupHelper.requireActiveUser(email);
        return repository.findByUserIdAndReadFalseOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(NotificationResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(String email, Long id) {
        User user = lookupHelper.requireActiveUser(email);
        Notification notification = repository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        notification.setRead(true);
        return NotificationResponse.fromEntity(repository.save(notification));
    }

    @Override
    @Transactional
    public int markAllAsRead(String email) {
        User user = lookupHelper.requireActiveUser(email);
        return repository.markAllAsReadByUserId(user.getId());
    }

    @Override
    @Transactional
    public void deleteNotification(String email, Long id) {
        User user = lookupHelper.requireActiveUser(email);
        Notification notification = repository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        repository.delete(notification);
    }
}
