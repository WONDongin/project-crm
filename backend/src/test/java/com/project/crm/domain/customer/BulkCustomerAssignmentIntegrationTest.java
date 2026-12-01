// 동시 일괄 배정 요청의 충돌 및 전체 트랜잭션 정합성 검증
package com.project.crm.domain.customer;

import com.project.crm.domain.activity.ActivityLog;
import com.project.crm.domain.activity.ActivityLogRepository;
import com.project.crm.domain.notification.NotificationRepository;
import com.project.crm.domain.notification.NotificationService;
import com.project.crm.domain.notification.NotificationType;
import com.project.crm.domain.user.User;
import com.project.crm.domain.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({AdminCustomerAssignmentService.class, NotificationService.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class BulkCustomerAssignmentIntegrationTest {

    @Autowired UserRepository users;
    @Autowired CustomerRepository customers;
    @Autowired ActivityLogRepository activities;
    @Autowired NotificationRepository notifications;
    @Autowired AdminCustomerAssignmentService service;
    @Autowired PlatformTransactionManager transactionManager;

    // 서로 다른 트랜잭션에서 동일 고객과 각자 다른 고객을 동시에 배정
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void overlappingRequestsAllowOnlyOneBatchAndLeaveLoserUnchanged() throws Exception {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        Fixture fixture = tx.execute(status -> {
            User adminA = user("bulk-admin-a@example.com", "ROLE_ADMIN");
            User adminB = user("bulk-admin-b@example.com", "ROLE_ADMIN");
            User counselorA = user("bulk-counselor-a@example.com", "ROLE_CONSULTANT");
            User counselorB = user("bulk-counselor-b@example.com", "ROLE_CONSULTANT");
            Customer shared = customer("01033333331");
            Customer firstOnly = customer("01033333332");
            Customer secondOnly = customer("01033333333");
            activities.save(ActivityLog.builder().customer(shared).content("신청 접수").build());
            activities.save(ActivityLog.builder().customer(firstOnly).content("신청 접수").build());
            activities.save(ActivityLog.builder().customer(secondOnly).content("신청 접수").build());
            return new Fixture(adminA.getEmail(), adminB.getEmail(), counselorA.getUserId(),
                    counselorB.getUserId(), shared.getCustomerId(), firstOnly.getCustomerId(), secondOnly.getCustomerId());
        });

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        int first;
        int second;
        try {
            var a = pool.submit(() -> assign(ready, start, List.of(fixture.shared(), fixture.firstOnly()),
                    fixture.counselorA(), fixture.adminA()));
            var b = pool.submit(() -> assign(ready, start, List.of(fixture.secondOnly(), fixture.shared()),
                    fixture.counselorB(), fixture.adminB()));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            first = a.get(20, TimeUnit.SECONDS);
            second = b.get(20, TimeUnit.SECONDS);
        } finally {
            start.countDown();
            pool.shutdownNow();
        }

        assertThat(List.of(first, second)).containsExactlyInAnyOrder(200, 409);
        long winningCounselor = first == 200 ? fixture.counselorA() : fixture.counselorB();
        long winningOnly = first == 200 ? fixture.firstOnly() : fixture.secondOnly();
        long losingOnly = first == 200 ? fixture.secondOnly() : fixture.firstOnly();

        // 성공한 두 고객만 배정·상태 변경·접수 기록 연결·알림 생성 검증
        tx.executeWithoutResult(status -> {
            for (Long id : List.of(fixture.shared(), winningOnly)) {
                var customer = customers.findById(id).orElseThrow();
                assertThat(customer.getCounselor().getUserId()).isEqualTo(winningCounselor);
                assertThat(customer.getStatus()).isEqualTo("IN_PROGRESS");
            }
            var loser = customers.findById(losingOnly).orElseThrow();
            assertThat(loser.getCounselor()).isNull();
            assertThat(loser.getStatus()).isEqualTo("NEW");
            var relevantLogs = activities.findAll().stream()
                    .filter(log -> List.of(fixture.shared(), winningOnly, losingOnly).contains(log.getCustomer().getCustomerId()))
                    .toList();
            assertThat(relevantLogs).hasSize(3);
            assertThat(relevantLogs).filteredOn(log -> log.getCustomer().getCustomerId() != losingOnly)
                    .allMatch(log -> log.getCounselor() != null
                            && log.getCounselor().getUserId().equals(winningCounselor));
            assertThat(relevantLogs).filteredOn(log -> log.getCustomer().getCustomerId() == losingOnly)
                    .allMatch(log -> log.getCounselor() == null);
            assertThat(notifications.findAll()).filteredOn(n -> n.getNotificationType() == NotificationType.CUSTOMER_ASSIGNED
                    && List.of(fixture.shared(), winningOnly, losingOnly).contains(n.getCustomer().getCustomerId()))
                    .hasSize(2).allMatch(n -> n.getRecipient().getUserId().equals(winningCounselor));
        });
    }

    // 스레드별 서비스 트랜잭션 진입 및 충돌 응답 확인
    private int assign(CountDownLatch ready, CountDownLatch start, List<Long> ids,
            long counselor, String admin) throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("동시 요청 시작 실패");
        try {
            assertThat(service.bulkAssignCounselor(ids, counselor, admin)).isEqualTo(2);
            return 200;
        } catch (ResponseStatusException exception) {
            return exception.getStatusCode().value();
        }
    }

    private User user(String email, String role) {
        return users.save(User.builder().email(email).name(email).password("hash")
                .roles(role).specialty("BACKEND").build());
    }

    private Customer customer(String phone) {
        return customers.save(Customer.builder().name("일괄 배정 고객").phone(phone)
                .birthDate(LocalDate.of(2000, 1, 1)).interestCourse("JAVA").leadSource("WEB").build());
    }

    private record Fixture(String adminA, String adminB, long counselorA, long counselorB,
            long shared, long firstOnly, long secondOnly) {}
}
