// 인증 사용자 기본 정보 DTO
package com.project.crm.domain.user.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CustomPrincipal {
    private String email;
    private String name;
}
