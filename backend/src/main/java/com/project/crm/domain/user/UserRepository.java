// 사용자 계정 데이터 접근 리포지토리
package com.project.crm.domain.user;
// JPA Repository 인터페이스

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    // 역할 및 상태별 사용자 수 조회
    long countByRolesAndStatus(String roles, String status);

    // 이메일로 사용자 조회
    Optional<User> findByEmail(String email);

    // 이메일 및 상태로 사용자 잠금 조회
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findByEmailAndStatus(String email, String status);

    // 이메일 기준 업무용 사용자 조회
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select u from User u where u.email = :email")
    Optional<User> findByEmailForWork(@Param("email") String email);

    // ID 기준 업무용 사용자 조회
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select u from User u where u.userId = :id")
    Optional<User> findByIdForWork(@Param("id") Long id);

    // 계정 변경을 직렬화하여 마지막 활성 관리자와 상태 전환을 보호한다.
    // 담당자 배정도 같은 순서(users -> customers)를 사용한다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u order by u.userId")
    List<User> findAllForAdministration();

    // 이메일 중복 확인
    boolean existsByEmailIgnoreCase(String email);
    // 본인 제외 이메일 중복 확인
    boolean existsByEmailIgnoreCaseAndUserIdNot(String email, Long userId);

    // 배정 가능한 상담사 목록 조회
    List<User> findByRolesAndStatusOrderByNameAscUserIdAsc(
            String roles,
            String status
    );
}