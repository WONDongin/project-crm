// 관리자 고객 담당 상담사 배정 서비스
package com.project.crm.domain.customer;

import com.project.crm.domain.activity.ActivityLog;
import com.project.crm.domain.activity.ActivityLogRepository;
import com.project.crm.domain.user.User;
import com.project.crm.domain.notification.NotificationService;
import com.project.crm.domain.user.UserRepository;
import com.project.crm.domain.user.dto.UserResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.HashSet;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
// 관리자페이지_담당자 배정 서비스
public class AdminCustomerAssignmentService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;
    private final NotificationService notificationService;

    // 배정 가능한 활성 상담사 목록 조회
    public List<UserResponseDto> getCounselors() {
        var counts = customerRepository.countAssignments().stream().collect(java.util.stream.Collectors.toMap(
                CustomerRepository.AssignmentCount::getUserId, CustomerRepository.AssignmentCount::getCustomerCount));
        return userRepository
                .findByRolesAndStatusOrderByNameAscUserIdAsc(
                        "ROLE_CONSULTANT",
                        "ACTIVE"
                )
                .stream()
                .map(user -> UserResponseDto.from(user, counts.getOrDefault(user.getUserId(), 0L)))
                .toList();
    }

    // 고객 담당 상담사 배정 및 변경
    @Transactional
    public void assignCounselor(Long customerId, Long counselorId, String actorEmail) {
        var lockedUsers = userRepository.findAllForAdministration();
        requireAdmin(lockedUsers, actorEmail);
        User counselor = requireCounselor(lockedUsers, counselorId);
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "고객을 찾을 수 없습니다."));

        applyAssignment(customer, counselor);

        // 단건 배정 시 미배정 신청 접수 기록 연결
        connectReceivedLogs(List.of(customerId), counselor);
    }

    // 일괄 배정 전체를 하나의 트랜잭션으로 처리
    @Transactional
    public int bulkAssignCounselor(List<Long> customerIds, Long counselorId, String actorEmail) {
        if (customerIds == null || customerIds.isEmpty() || customerIds.size() > 100
                || customerIds.stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(customerIds).size() != customerIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "고객 ID를 중복 없이 1~100개 선택해 주세요.");
        }

        // 기존 계정 관리·단건 배정·스케줄러와 동일한 사용자 → 고객 잠금 순서
        var lockedUsers = userRepository.findAllForAdministration();
        requireAdmin(lockedUsers, actorEmail);
        User counselor = requireCounselor(lockedUsers, counselorId);
        List<Customer> customers = customerRepository.findAllForAssignment(customerIds);

        // 잠금 획득 후 실제 미배정 상태 재검증, 한 건이라도 충돌하면 전체 취소
        if (customers.size() != customerIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "존재하지 않는 고객이 포함되어 있습니다.");
        }
        if (customers.stream().anyMatch(customer -> customer.getCounselor() != null)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "이미 배정된 고객이 포함되어 있습니다. 목록을 다시 확인해 주세요.");
        }

        // 고객 변경·접수 기록 연결·알림 생성의 원자성 유지
        customers.forEach(customer -> applyAssignment(customer, counselor));
        connectReceivedLogs(customerIds, counselor);
        return customers.size();
    }

    // 활성 상담사 여부를 잠금 상태에서 재검증
    private User requireCounselor(List<User> lockedUsers, Long counselorId) {
        User counselor = lockedUsers.stream().filter(u -> u.getUserId().equals(counselorId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "상담사를 찾을 수 없습니다."));
        if (!"ROLE_CONSULTANT".equals(counselor.getRoles())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "상담사 계정만 담당자로 배정할 수 있습니다.");
        }
        if (!"ACTIVE".equals(counselor.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "활성 상태인 상담사만 배정할 수 있습니다.");
        }
        return counselor;
    }

    // 단건·일괄 배정 공통 상태 변경 및 알림 생성
    private void applyAssignment(Customer customer, User counselor) {
        // 기존 담당자와 비교해 실제 배정 변경 건만 알림 발행
        boolean changed = customer.getCounselor() == null
                || !counselor.getUserId().equals(customer.getCounselor().getUserId());
        customer.setCounselor(counselor);
        if (changed) {
            notificationService.notifyAssigned(customer, counselor);
        }

        // 기존 고객의 상태는 유지하고 신규 고객만 진행 중으로 변경
        if ("NEW".equals(customer.getStatus())) {
            customer.setStatus("IN_PROGRESS");
        }
    }

    // 미배정 신청 접수 기록 일괄 조회 후 변경 감지로 상담사 연결
    private void connectReceivedLogs(List<Long> customerIds, User counselor) {
        List<ActivityLog> logs = activityLogRepository
                .findByCustomer_CustomerIdInAndCreatedByAndActivityResultAndCounselorIsNull(
                        customerIds, "SYSTEM", "RECEIVED");
        logs.forEach(log -> log.setCounselor(counselor));
    }

    // 고객 담당 상담사 배정 해제
    @Transactional
    public void unassignCounselor(Long customerId, String actorEmail) {
        requireAdmin(userRepository.findAllForAdministration(), actorEmail);
        var customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "고객을 찾을 수 없습니다."));
        customer.setCounselor(null);
        // 상태·최근 상담일·과거 상담 기록은 유지한다.
    }
    // 활성 관리자 권한 확인
    private void requireAdmin(List<User> users, String email) {
        if (users.stream().noneMatch(u -> u.getEmail().equals(email) && "ROLE_ADMIN".equals(u.getRoles()) && "ACTIVE".equals(u.getStatus())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "활성 관리자만 담당자를 변경할 수 있습니다.");
    }
}
