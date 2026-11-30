// 관리자 계정 관리 API
package com.project.crm.api.admin;

import com.project.crm.common.response.ApiResponse;
import com.project.crm.domain.user.AdminUserService;
import com.project.crm.domain.user.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/admin/users") @RequiredArgsConstructor
public class AdminUserController {
    private final AdminUserService users;
    // 사용자 목록 검색 및 페이징
    @GetMapping
    public ApiResponse<UserPageResponseDto> list(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String roles,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return ApiResponse.success(users.list(auth.getName(), keyword, roles, status, page, size));
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    // 사용자 계정 생성
    public ApiResponse<UserResponseDto> create(@Valid @RequestBody AdminUserRequestDto.Create request,Authentication auth) {
        return ApiResponse.success(users.create(auth.getName(),request),"계정이 생성되었습니다.");
    }
    // 사용자 정보 및 권한 수정
    @PatchMapping("/{id}")
    public ApiResponse<AdminUserRequestDto.Change> update(@PathVariable Long id,@Valid @RequestBody AdminUserRequestDto.Update request,Authentication auth) {
        return ApiResponse.success(users.update(id,auth.getName(),request),"계정 정보가 수정되었습니다.");
    }
    // 사용자 비밀번호 초기화
    @PostMapping("/{id}/password")
    public ApiResponse<AdminUserRequestDto.Change> password(@PathVariable Long id,@Valid @RequestBody AdminUserRequestDto.Password request,Authentication auth) {
        return ApiResponse.success(users.resetPassword(id,auth.getName(),request.password()),"비밀번호가 초기화되었습니다.");
    }
}
