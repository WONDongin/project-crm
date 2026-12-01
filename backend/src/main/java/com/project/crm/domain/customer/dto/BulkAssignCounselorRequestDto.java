// 미배정 고객 일괄 배정 요청 및 입력값 검증 DTO
package com.project.crm.domain.customer.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BulkAssignCounselorRequestDto(
        // 한 요청당 1~100명의 고객 ID 검증
        @NotEmpty @Size(max = 100) List<@NotNull @Positive Long> customerIds,
        @NotNull @Positive Long counselorId
) {}
