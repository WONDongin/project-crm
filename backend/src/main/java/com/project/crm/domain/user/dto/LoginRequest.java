// 로그인 요청 DTO
package com.project.crm.domain.user.dto;

import lombok.Getter;

@Getter
public class LoginRequest {
    private String email;
    private String password;
}
