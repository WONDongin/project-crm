// 로그인 사용자의 알림 목록, 읽음 상태 및 삭제 API
package com.project.crm.api.user;

import com.project.crm.common.response.ApiResponse;
import com.project.crm.domain.notification.NotificationService;
import com.project.crm.domain.notification.dto.NotificationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notifications;

    // 본인 알림 목록 조회
    @GetMapping
    public ApiResponse<Page<NotificationResponse>> list(Authentication authentication,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(notifications.list(authentication.getName(), page, size));
    }

    // 읽지 않은 알림 유무 조회
    @GetMapping("/unread")
    public ApiResponse<Boolean> unread(Authentication authentication) {
        return ApiResponse.success(notifications.hasUnread(authentication.getName()));
    }

    // 전체 읽음 처리
    @PatchMapping("/read")
    public ApiResponse<Void> read(Authentication authentication) {
        notifications.markAllRead(authentication.getName());
        return ApiResponse.success(null);
    }

    // 개별 알림 소프트 삭제
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        notifications.deleteOne(authentication.getName(), id);
        return ApiResponse.success(null);
    }

    // 본인 전체 알림 소프트 삭제
    @DeleteMapping
    public ApiResponse<Void> deleteAll(Authentication authentication) {
        notifications.deleteAll(authentication.getName());
        return ApiResponse.success(null);
    }
}
