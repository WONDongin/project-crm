// 상담 신청 접수 기록 저장 서비스
package com.project.crm.domain.activity;
// 상담 기록 비즈니스 로직

import org.springframework.stereotype.Service;

import com.project.crm.domain.customer.Customer;
import com.project.crm.domain.notification.NotificationService;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ActivityLogService {
    private final ActivityLogRepository activityLogRepository;
    private final com.project.crm.domain.user.UserRepository userRepository;

    private final NotificationService notificationService;

    // 상담 신청시  ACTIVITY_LOG 자동 생성
    public void createReceivedLog(
            Customer customer,
            String consultType,
            String preferredTime,
            String content
    ) {

        // 관리자 알림 수신자 확정 및 사용자 → 고객 순서 잠금 유지
        var lockedUsers = userRepository.findAllForAdministration();
        ActivityLog activityLog = ActivityLog.builder()
                .customer(customer)
                .counselor(customer.getCounselor())
                .createdBy("SYSTEM")
                .consultType(consultType)
                .activityResult("RECEIVED")
                .preferredTime(preferredTime)
                .content(content)
                .build();

        // 접수 기록과 신규 신청 알림을 동일 트랜잭션으로 저장
        activityLogRepository.save(activityLog);
        notificationService.notifyNewApplication(activityLog, lockedUsers);
    }
}