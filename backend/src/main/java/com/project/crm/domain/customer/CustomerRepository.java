// 고객 데이터 접근 리포지토리
package com.project.crm.domain.customer;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// 고객 리포지토리 (데이터베이스 접근)
public interface CustomerRepository extends JpaRepository<Customer, Long>, JpaSpecificationExecutor<Customer> {
    // 검색 조건에 따른 고객 페이징 조회
    @Override
    @EntityGraph(attributePaths = "counselor")
    Page<Customer> findAll(
            Specification<Customer> specification,
            Pageable pageable);

    // 24시간 미배정·3일 미상담 가능 고객 ID 선별
    @Query("""
        select c.customerId from Customer c
        where (c.counselor is null and c.createdAt <= :unassignedCutoff)
           or (c.counselor is not null and coalesce(c.lastActivityAt, c.createdAt) <= :overdueCutoff)
        order by c.customerId
        """)
    List<Long> findNotificationCandidateIds(
            @Param("unassignedCutoff") java.time.LocalDateTime unassignedCutoff,
            @Param("overdueCutoff") java.time.LocalDateTime overdueCutoff);

    // 미배정 고객 수 조회
    long countByCounselorIsNull();

    // 미배정 고객 페이징 조회
    @EntityGraph(attributePaths = "counselor")
    Page<Customer> findByCounselorIsNull(Pageable pageable);

    // 전체 고객 상태별 집계
    @Query("select c.status as status, count(c) as customerCount from Customer c group by c.status")
    List<StatusCount> countAllStatuses();

    interface StatusCount { String getStatus(); long getCustomerCount(); }
    // 담당 상담사별 고객 상태 집계
    @Query("select c.status as status, count(c) as customerCount from Customer c where c.counselor.userId = :id group by c.status")
    List<StatusCount> countStatusesForCounselor(@Param("id") Long id);

    // 최근 상담 이력이 있는 담당 고객 조회
    @EntityGraph(attributePaths = "counselor")
    Page<Customer> findByCounselor_UserIdAndLastActivityAtIsNotNull(
            Long id, Pageable pageable);

    interface AssignmentCount { Long getUserId(); long getCustomerCount(); }
    // 상담사별 담당 고객 수 집계
    @Query("select c.counselor.userId as userId, count(c) as customerCount from Customer c where c.counselor is not null group by c.counselor.userId")
    List<AssignmentCount> countAssignments();

    // 지정 상담사별 담당 고객 수 집계
    @Query("select c.counselor.userId as userId, count(c) as customerCount from Customer c where c.counselor.userId in :ids group by c.counselor.userId")
    List<AssignmentCount> countAssignmentsForUsers(@Param("ids") List<Long> ids);

    // 담당 고객 변경용 잠금 조회
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.counselor.userId = :userId order by c.customerId")
    List<Customer> findAssignedForUpdate(@Param("userId") Long userId);

    // 상담사별 고객 조회
    List<Customer> findByCounselor_UserId(Long counselorId);

    // 상세 조회에서는 변경용 비관적 쓰기 잠금을 사용하지 않는다.
    Optional<Customer> findByCustomerIdAndCounselor_UserId(Long customerId, Long counselorId);

    // 고객 변경용 잠금 조회
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select customer from Customer customer where customer.customerId = :customerId")
    Optional<Customer> findByIdForUpdate(@Param("customerId") Long customerId);

    // 일괄 배정 대상 고객을 ID 오름차순으로 잠금 조회
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.customerId in :ids order by c.customerId")
    List<Customer> findAllForAssignment(@Param("ids") List<Long> ids);

    // 담당 상담사의 변경 가능한 고객 조회
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select customer
        from Customer customer
        where customer.customerId = :customerId
          and customer.counselor.userId = :counselorId
        """)
    Optional<Customer> findAccessibleForConsultant(
        @Param("customerId") Long customerId,
        @Param("counselorId") Long counselorId
    );

    // 전화번호 및 생년월일 기반 중복 고객 조회
    @Query("""
        select c from Customer c
        where replace(replace(replace(replace(replace(replace(c.phone, '-', ''), ' ', ''), '(', ''), ')', ''), '.', ''), '+', '') = :phone
          and c.birthDate is not distinct from :birthDate
          and c.customerId <> :excludedId
        """)
    List<Customer> findIdentityMatches(@Param("phone") String phone,
            @Param("birthDate") LocalDate birthDate, @Param("excludedId") Long excludedId);

    // 상담신청_기존 고객 여부 판단
    Optional<Customer> findByPhoneAndBirthDate(
        String phone,
        LocalDate birthDate
    );
}

