// 관리자 담당 상담사 배정 API 테스트
package com.project.crm.api.admin;

import com.project.crm.config.security.*;
import com.project.crm.domain.customer.*;
import com.project.crm.domain.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminCustomerController.class) @Import(SecurityConfig.class)
class AdminCustomerAssignmentControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean CustomerService customers;
    @MockitoBean AdminCustomerAssignmentService assignments;
    @MockitoBean UserRepository users;
    @MockitoBean JwtUtil jwtUtil;
    @MockitoBean com.project.crm.domain.customer.CustomerBrowseService browse;
    // 로그인 테스트 준비
    private UsernamePasswordAuthenticationToken login(String role) { return new UsernamePasswordAuthenticationToken("admin@example.com",null,List.of(new SimpleGrantedAuthority(role))); }
    // 관리자 배정 해제 요청 및 인증 주체 검증
    @Test void explicitDeleteRequiresAdminAndUsesAuthenticatedActor() throws Exception {
        mvc.perform(delete("/admin/customers/10/counselor")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/admin/customers/10/counselor").with(authentication(login("ROLE_CONSULTANT")))).andExpect(status().isForbidden());
        mvc.perform(delete("/admin/customers/10/counselor").with(authentication(login("ROLE_ADMIN")))).andExpect(status().isOk());
        verify(assignments).unassignCounselor(10L,"admin@example.com");
    }
    // 일괄 배정 요청 권한·DTO 검증 및 관리자 인증 주체 전달
    @Test void bulkAssignmentChecksRoleAndRequestBeforeServiceCall() throws Exception {
        String path = "/admin/customers/bulk/counselor";
        String body = "{\"customerIds\":[10,11],\"counselorId\":20}";
        mvc.perform(patch(path).contentType("application/json").content(body)).andExpect(status().isUnauthorized());
        mvc.perform(patch(path).with(authentication(login("ROLE_CONSULTANT"))).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        mvc.perform(patch(path).with(authentication(login("ROLE_ADMIN"))).contentType("application/json")
                .content("{\"customerIds\":[],\"counselorId\":20}")).andExpect(status().isBadRequest());
        verifyNoInteractions(assignments);

        when(assignments.bulkAssignCounselor(List.of(10L, 11L), 20L, "admin@example.com")).thenReturn(2);
        mvc.perform(patch(path).with(authentication(login("ROLE_ADMIN"))).contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(2));
        verify(assignments).bulkAssignCounselor(List.of(10L, 11L), 20L, "admin@example.com");
    }

    // 빈 배정 요청의 자동 해제 방지 검증
    @Test void emptyAssignmentRequestDoesNotImplicitlyUnassignCustomer() throws Exception {
        mvc.perform(patch("/admin/customers/10/counselor").with(authentication(login("ROLE_ADMIN"))).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());verifyNoInteractions(assignments);
    }
}
