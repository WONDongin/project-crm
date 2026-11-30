// 사용자 목록 페이징 응답 DTO
package com.project.crm.domain.user.dto;

import java.util.List;

// 사용자 목록·페이징 정보 및 계정 관리 제한 여부 응답
public record UserPageResponseDto(
        List<UserResponseDto> content,
        int number,
        int size,
        long totalElements,
        int totalPages,
        boolean accountManagementReadOnly
) {}