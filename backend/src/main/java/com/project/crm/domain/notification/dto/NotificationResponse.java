// 알림 목록 응답 DTO 및 관련 고객 화면 이동 정보
package com.project.crm.domain.notification.dto;

import com.project.crm.domain.notification.Notification;
import com.project.crm.domain.notification.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(Long notificationId, Long customerId,
        NotificationType notificationType, String message, boolean isRead, LocalDateTime createdAt) {

    // 엔티티에서 화면에 필요한 알림 정보만 변환
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getNotificationId(),
                notification.getCustomer().getCustomerId(), notification.getNotificationType(),
                notification.getMessage(), notification.isRead(), notification.getCreatedAt());
    }
}
