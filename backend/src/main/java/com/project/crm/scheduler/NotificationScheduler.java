// 미상담·미배정 고객 주기적 탐지 및 알림 생성 스케줄러
package com.project.crm.scheduler;

import com.project.crm.domain.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@EnableScheduling
@RequiredArgsConstructor
public class NotificationScheduler {

    private final NotificationService notifications;

    // 서버 기동 5초 후 첫 탐지, 이후 작업 종료 기준 10분 간격 실행
    @Scheduled(initialDelayString = "${app.notifications.initial-delay-ms:5000}",
            fixedDelayString = "${app.notifications.interval-ms:600000}")
    public void checkOverdueCustomers() {
        notifications.generateOverdueNotifications(LocalDateTime.now());
    }
}
