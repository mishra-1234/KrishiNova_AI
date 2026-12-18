package com.krishinova.backend.service;

import com.krishinova.backend.dto.response.NotificationResponse;
import com.krishinova.backend.dto.response.PageResponse;

import java.util.List;

public interface NotificationService {

    PageResponse<NotificationResponse> getMyNotifications(String email, int page, int size);

    List<NotificationResponse> getUnreadNotifications(String email);

    NotificationResponse markAsRead(String email, Long id);

    int markAllAsRead(String email);

    void deleteNotification(String email, Long id);
}
