// 공통 코드 조회 응답 DTO
package com.project.crm.domain.code.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CodeResponseDto {

    private String code;
    private String name;
}