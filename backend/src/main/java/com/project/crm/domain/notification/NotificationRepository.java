// 사용자 알림 조회, 중복 확인 및 읽음·삭제 일괄 처리 리포지토리
package com.project.crm.domain.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // 수신자 기준 조회 및 상담사 담당 고객 접근 제한
    @Query("""
        select n from Notification n
        where n.recipient.userId = :userId and n.deletedAt is null
          and n.notificationType in :types
          and (:admin = true or n.customer.counselor = n.recipient)
        """)
    Page<Notification> findVisible(@Param("userId") Long userId,
            @Param("admin") boolean admin, @Param("types") Collection<NotificationType> types,
            Pageable pageable);

    // 읽지 않은 알림 존재 여부 확인
    @Query("""
        select count(n) from Notification n
        where n.recipient.userId = :userId and n.deletedAt is null and n.read = false
          and n.notificationType in :types
          and (:admin = true or n.customer.counselor = n.recipient)
        """)
    long countUnread(@Param("userId") Long userId, @Param("admin") boolean admin,
            @Param("types") Collection<NotificationType> types);

    // 삭제 기록까지 포함한 알림 중복 확인
    boolean existsByRecipient_UserIdAndCustomer_CustomerIdAndNotificationTypeAndEventKey(
            Long userId, Long customerId, NotificationType type, String eventKey);

    // 최근 배정 발생 건 조회, 삭제 여부와 관계없이 배정 기준 유지
    Optional<Notification> findFirstByCustomer_CustomerIdAndNotificationTypeOrderByNotificationIdDesc(
            Long customerId, NotificationType type);

    // 사용자 본인 알림 읽음 처리
    @Modifying
    @Query("update Notification n set n.read = true where n.recipient.userId = :userId and n.deletedAt is null and n.read = false")
    int markAllRead(@Param("userId") Long userId);

    // 수신자 조건을 포함한 개별 소프트 삭제
    @Modifying
    @Query("""
        update Notification n set n.deletedAt = :now
        where n.notificationId = :id and n.recipient.userId = :userId and n.deletedAt is null
        """)
    int deleteOne(@Param("id") Long id, @Param("userId") Long userId, @Param("now") LocalDateTime now);

    // 사용자 본인 알림 전체 소프트 삭제
    @Modifying
    @Query("update Notification n set n.deletedAt = :now where n.recipient.userId = :userId and n.deletedAt is null")
    int deleteAllForUser(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
