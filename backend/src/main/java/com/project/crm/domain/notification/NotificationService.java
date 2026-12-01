// 알림 생성 정책, 수신자 접근 제어 및 알림 상태 관리 서비스
package com.project.crm.domain.notification;

import com.project.crm.domain.activity.ActivityLog;
import com.project.crm.domain.customer.Customer;
import com.project.crm.domain.customer.CustomerRepository;
import com.project.crm.domain.notification.dto.NotificationResponse;
import com.project.crm.domain.user.User;
import com.project.crm.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static com.project.crm.domain.notification.NotificationType.*;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private final NotificationRepository notifications;
    private final CustomerRepository customers;
    private final UserRepository users;

    // 신규 상담 신청 접수 기록 ID를 기준으로 활성 관리자에게 실시간 알림 생성
    public void notifyNewApplication(ActivityLog receipt, List<User> lockedUsers) {
        Customer customer = receipt.getCustomer();
        for (User admin : activeAdmins(lockedUsers)) {
            create(admin, customer, NEW_CUSTOMER, "receipt:" + receipt.getActivityId(),
                    customer.getName() + " 고객이 상담을 신청했습니다.");
        }
    }

    // 담당자 변경이 실제 발생한 경우 새로운 배정 알림 생성
    public void notifyAssigned(Customer customer, User counselor) {
        create(counselor, customer, CUSTOMER_ASSIGNED, "assignment:" + UUID.randomUUID(),
                customer.getName() + " 고객이 담당 고객으로 배정되었습니다.");
    }

    // 스케줄러 배치 실행 및 사용자 → 고객 잠금 순서 일치로 중복 생성 방지
    public void generateOverdueNotifications(LocalDateTime now) {
        List<User> lockedUsers = users.findAllForAdministration();
        List<User> admins = activeAdmins(lockedUsers);
        var ids = customers.findNotificationCandidateIds(now.minusHours(24), now.minusDays(3));

        for (Long id : ids) {
            customers.findByIdForUpdate(id).ifPresent(customer -> checkCustomer(customer, admins, now));
        }
    }

    // 최근 상담일·배정 알림 기준 미상담 및 미배정 기간 계산
    private void checkCustomer(Customer customer, List<User> admins, LocalDateTime now) {
        var assignment = notifications
                .findFirstByCustomer_CustomerIdAndNotificationTypeOrderByNotificationIdDesc(
                        customer.getCustomerId(), CUSTOMER_ASSIGNED);
        String assignmentKey = assignment.map(n -> n.getNotificationId().toString()).orElse("initial");

        if (customer.getCounselor() == null) {
            // 배정 이력이 있는 고객은 마지막 고객 수정 시각을 해제 기준으로 활용
            LocalDateTime since = (assignment.isPresent() || !"NEW".equals(customer.getStatus()))
                    && customer.getUpdatedAt() != null
                    ? customer.getUpdatedAt() : customer.getCreatedAt();
            if (!since.isAfter(now.minusHours(24))) {
                for (User admin : admins) {
                    create(admin, customer, UNASSIGNED_CUSTOMER, "unassigned:" + assignmentKey,
                            customer.getName() + " 고객이 24시간 이상 미배정 상태입니다.");
                }
            }
            return;
        }

        User counselor = customer.getCounselor();
        if (!"ACTIVE".equals(counselor.getStatus()) || !"ROLE_CONSULTANT".equals(counselor.getRoles())) {
            return;
        }

        // 신청 접수 기록을 제외한 최근 상담일, 최초 고객 등록일, 최근 배정일 중 가장 늦은 시각 사용
        LocalDateTime since = customer.getLastActivityAt() == null
                ? customer.getCreatedAt() : customer.getLastActivityAt();
        if (assignment.isPresent()
                && assignment.get().getRecipient().getUserId().equals(counselor.getUserId())
                && assignment.get().getCreatedAt().isAfter(since)) {
            since = assignment.get().getCreatedAt();
        }
        if (since.isAfter(now.minusDays(3))) {
            return;
        }

        // 동일 상담 누락 기간은 한 번만 생성, 새 상담 또는 재배정 이후 재알림 허용
        String eventKey = "overdue:" + assignmentKey + ":" + since.withNano(0);
        String message = customer.getName() + " 고객의 상담 기록이 3일 이상 없습니다.";
        create(counselor, customer, CONSULT_OVERDUE, eventKey, message);
        for (User admin : admins) {
            create(admin, customer, CONSULT_OVERDUE, eventKey, message);
        }
    }

    // 삭제된 알림도 중복 검증 대상에 포함, DB UNIQUE 제약으로 최종 보호
    private void create(User recipient, Customer customer, NotificationType type,
            String eventKey, String message) {
        if (notifications.existsByRecipient_UserIdAndCustomer_CustomerIdAndNotificationTypeAndEventKey(
                recipient.getUserId(), customer.getCustomerId(), type, eventKey)) {
            return;
        }
        notifications.save(Notification.builder()
                .recipient(recipient)
                .customer(customer)
                .notificationType(type)
                .eventKey(eventKey)
                .message(message)
                .build());
    }

    // 최신순 알림 목록 및 페이지 단위 조회
    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(String email, int page, int size) {
        User user = authenticatedUser(email);
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "올바른 페이지 정보를 입력해 주세요.");
        }
        return notifications.findVisible(user.getUserId(), isAdmin(user), visibleTypes(user),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "notificationId")))
                .map(NotificationResponse::from);
    }

    // 상단 파란 점 활성화를 위한 미확인 알림 여부
    @Transactional(readOnly = true)
    public boolean hasUnread(String email) {
        User user = authenticatedUser(email);
        return notifications.countUnread(user.getUserId(), isAdmin(user), visibleTypes(user)) > 0;
    }

    // 알림 목록 열람 후 본인 알림 읽음 상태 처리
    public void markAllRead(String email) {
        notifications.markAllRead(authenticatedUser(email).getUserId());
    }

    // 개별 알림 삭제, 다른 수신자의 ID 요청 차단
    public void deleteOne(String email, Long id) {
        if (notifications.deleteOne(id, authenticatedUser(email).getUserId(), LocalDateTime.now()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "알림을 찾을 수 없습니다.");
        }
    }

    // 본인 알림 전체 삭제, 중복 생성 방지 기록 보존
    public void deleteAll(String email) {
        notifications.deleteAllForUser(authenticatedUser(email).getUserId(), LocalDateTime.now());
    }

    // 로그인 이메일로 수신자 확인 및 계정 활성 상태 검증
    private User authenticatedUser(String email) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인 정보를 확인할 수 없습니다."));
        if (!"ACTIVE".equals(user.getStatus())
                || (!isAdmin(user) && !"ROLE_CONSULTANT".equals(user.getRoles()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "알림 조회 권한이 없습니다.");
        }
        return user;
    }

    // 관리자와 상담사 알림 유형 분리
    private List<NotificationType> visibleTypes(User user) {
        return isAdmin(user) ? List.of(NEW_CUSTOMER, UNASSIGNED_CUSTOMER, CONSULT_OVERDUE)
                : List.of(CUSTOMER_ASSIGNED, CONSULT_OVERDUE);
    }

    private boolean isAdmin(User user) {
        return "ROLE_ADMIN".equals(user.getRoles());
    }

    // 활성 관리자 계정만 알림 수신 대상으로 선택
    private List<User> activeAdmins(List<User> recipients) {
        return recipients.stream()
                .filter(user -> isAdmin(user) && "ACTIVE".equals(user.getStatus()))
                .toList();
    }
}
