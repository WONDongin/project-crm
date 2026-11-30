// 사용자 조회 응답 DTO
package com.project.crm.domain.user.dto;

import com.project.crm.domain.user.User;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class UserResponseDto {
    private Long userId;
    private String name;
    private String email;
    private String roles;
    private String specialty;
    private String status;
    private LocalDateTime lastLoginAt;
    private String memo;
    private long assignedCustomerCount;

    // 사용자 정보 응답 변환
    public static UserResponseDto from(User user) { return from(user, 0); }

    // 담당 고객 수를 포함한 사용자 응답 변환
    public static UserResponseDto from(User user, long assignedCustomerCount) {
        return new UserResponseDto(
                user.getUserId(),
                user.getName(),
                user.getEmail(),
                user.getRoles(),
                user.getSpecialty(),
                user.getStatus(),
                user.getLastLoginAt(),
                user.getMemo(),
                assignedCustomerCount
        );
    }
}
