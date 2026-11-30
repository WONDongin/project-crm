// 상담사 대시보드 조회 API
package com.project.crm.api.consultant;

import com.project.crm.common.response.ApiResponse;
import com.project.crm.domain.customer.ConsultantDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/consultant/dashboard")
public class ConsultantDashboardController {
    private final ConsultantDashboardService dashboard;

    // 담당 고객 및 상담 현황 조회
    @GetMapping
    public ApiResponse<ConsultantDashboardService.Dashboard> get(Authentication authentication) {
        return ApiResponse.success(dashboard.get(authentication.getName()));
    }
}
