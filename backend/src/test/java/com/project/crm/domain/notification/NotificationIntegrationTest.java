// 알림 발생 조건, 중복 방지 및 수신자 접근 제어 통합 테스트
package com.project.crm.domain.notification;

import com.project.crm.domain.activity.ActivityLogService;
import com.project.crm.domain.customer.AdminCustomerAssignmentService;
import com.project.crm.domain.customer.Customer;
import com.project.crm.domain.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static com.project.crm.domain.notification.NotificationType.*;
import static org.assertj.core.api.Assertions.*;

@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({NotificationService.class, AdminCustomerAssignmentService.class, ActivityLogService.class})
class NotificationIntegrationTest {

    @Autowired TestEntityManager em;
    @Autowired NotificationService service;
    @Autowired NotificationRepository notifications;
    @Autowired AdminCustomerAssignmentService assignments;
    @Autowired ActivityLogService activities;

    User admin;
    User counselor;
    User other;
    Customer assigned;
    Customer unassigned;

    // 관리자·상담사와 배정/미배정 고객 준비
    @BeforeEach
    void setUp() {
        admin = user("admin@example.com", "ROLE_ADMIN");
        counselor = user("counselor@example.com", "ROLE_CONSULTANT");
        other = user("other@example.com", "ROLE_CONSULTANT");
        assigned = customer("01011111111", counselor);
        unassigned = customer("01022222222", null);
        em.clear();
        admin = em.find(User.class, admin.getUserId());
        counselor = em.find(User.class, counselor.getUserId());
        other = em.find(User.class, other.getUserId());
        assigned = em.find(Customer.class, assigned.getCustomerId());
        unassigned = em.find(Customer.class, unassigned.getCustomerId());
    }

    // 24시간 미배정과 3일 미상담 조건 및 수신 대상 검증
    @Test
    void scheduledAlertsUseDifferentTimeThresholdsAndRecipients() {
        LocalDateTime now = LocalDateTime.now();
        service.generateOverdueNotifications(now.plusDays(2));
        assertThat(service.list(admin.getEmail(), 0, 20).getContent())
                .extracting(n -> n.notificationType()).containsExactly(UNASSIGNED_CUSTOMER);
        assertThat(service.hasUnread(counselor.getEmail())).isFalse();

        service.generateOverdueNotifications(now.plusDays(4));
        assertThat(service.list(admin.getEmail(), 0, 20).getContent())
                .extracting(n -> n.notificationType())
                .containsExactlyInAnyOrder(UNASSIGNED_CUSTOMER, CONSULT_OVERDUE);
        assertThat(service.list(counselor.getEmail(), 0, 20).getContent())
                .extracting(n -> n.notificationType()).containsExactly(CONSULT_OVERDUE);
        assertThat(service.hasUnread(other.getEmail())).isFalse();
    }

    // 읽음 및 삭제 상태 관리와 동일 상담 누락 건 재생성 방지 검증
    @Test
    void dismissedAlertsAreNotRecreatedAndAnotherUserCannotDeleteThem() {
        LocalDateTime now = LocalDateTime.now().plusDays(4);
        service.generateOverdueNotifications(now);
        var alert = service.list(counselor.getEmail(), 0, 20).getContent().get(0);

        assertThatThrownBy(() -> service.deleteOne(other.getEmail(), alert.notificationId()))
                .isInstanceOf(ResponseStatusException.class);
        service.deleteOne(counselor.getEmail(), alert.notificationId());
        service.markAllRead(admin.getEmail());
        assertThat(service.hasUnread(admin.getEmail())).isFalse();
        service.deleteAll(admin.getEmail());
        em.flush();
        em.clear();

        service.generateOverdueNotifications(now);
        assertThat(service.list(counselor.getEmail(), 0, 20).getTotalElements()).isZero();
        assertThat(service.list(admin.getEmail(), 0, 20).getTotalElements()).isZero();
        assertThat(notifications.count()).isEqualTo(3);
    }

    // 신청 접수·담당자 배정 실시간 알림 및 담당자 변경 후 접근 차단 검증
    @Test
    void applicationAndAssignmentCreateNotificationsAndReassignmentHidesOldAlerts() {
        activities.createReceivedLog(unassigned, "PHONE", "PM", "상담 신청");
        assignments.assignCounselor(unassigned.getCustomerId(), counselor.getUserId(), admin.getEmail());
        assignments.assignCounselor(unassigned.getCustomerId(), counselor.getUserId(), admin.getEmail());

        assertThat(service.list(admin.getEmail(), 0, 20).getContent())
                .extracting(n -> n.notificationType()).containsExactly(NEW_CUSTOMER);
        assertThat(service.list(counselor.getEmail(), 0, 20).getContent())
                .extracting(n -> n.notificationType()).containsExactly(CUSTOMER_ASSIGNED);

        assignments.assignCounselor(unassigned.getCustomerId(), other.getUserId(), admin.getEmail());
        assertThat(service.list(counselor.getEmail(), 0, 20).getTotalElements()).isZero();
        assertThat(service.list(other.getEmail(), 0, 20).getContent())
                .extracting(n -> n.notificationType()).containsExactly(CUSTOMER_ASSIGNED);
    }

    // 테스트용 수신 계정 및 고객 생성
    private User user(String email, String role) {
        return em.persistAndFlush(User.builder().email(email).name(email).password("hash")
                .roles(role).specialty("BACKEND").build());
    }

    private Customer customer(String phone, User owner) {
        return em.persistAndFlush(Customer.builder().name("고객").phone(phone)
                .birthDate(LocalDate.of(1997, 12, 28)).interestCourse("JAVA")
                .leadSource("WEB").counselor(owner).build());
    }
}
