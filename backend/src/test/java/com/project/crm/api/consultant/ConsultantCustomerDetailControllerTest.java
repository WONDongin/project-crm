// 상담사 고객 상세 및 이력 API 테스트
package com.project.crm.api.consultant;

import com.project.crm.config.security.JwtUtil;
import com.project.crm.config.security.SecurityConfig;
import com.project.crm.domain.customer.ConsultantCustomerDetailService;
import com.project.crm.domain.customer.CustomerService;
import com.project.crm.domain.customer.dto.ConsultantCustomerDetailResponseDto;
import com.project.crm.domain.user.User;
import com.project.crm.domain.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import com.project.crm.domain.activity.dto.ActivityLogPageResponseDto;
import java.util.Optional;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ConsultantCustomerController.class)
@Import(SecurityConfig.class)
class ConsultantCustomerDetailControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean com.project.crm.domain.activity.ConsultantActivityLogService activityLogService;
    @MockitoBean com.project.crm.domain.customer.CustomerProfileService profileService;
    @MockitoBean CustomerService customerService;
    @MockitoBean ConsultantCustomerDetailService detailService;
    @MockitoBean UserRepository userRepository;
    @MockitoBean JwtUtil jwtUtil;
    @MockitoBean com.project.crm.domain.customer.CustomerBrowseService browse;



    // 고객 목록 검색 필터 및 인증 주체 검증
    @Test
    void pagedListBindsFiltersAndUsesAuthenticatedIdentity() throws Exception {
        given(browse.search("owner@example.com", false, "010", "ACTIVE", "JAVA", null, false, 1, 10))
                .willReturn(new com.project.crm.domain.customer.dto.CustomerPageResponseDto(List.of(), 1, 10, 11, 2));
        mockMvc.perform(get("/consultant/customers").with(authentication(login("ROLE_CONSULTANT")))
                .param("keyword", "010").param("status", "ACTIVE").param("interestCourse", "JAVA").param("page", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.number").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(11));
        verify(browse).search("owner@example.com", false, "010", "ACTIVE", "JAVA", null, false, 1, 10);
        mockMvc.perform(get("/consultant/customers")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/consultant/customers").with(authentication(login("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/consultant/customers").with(authentication(login("ROLE_CONSULTANT"))).param("page", "abc"))
                .andExpect(status().isBadRequest());
    }

    // 고객 정보 수정 인증 및 입력값 검증
    @Test void profileUsesLoginAndValidatesRequest() throws Exception {
        var request = new com.project.crm.domain.customer.dto.UpdateCustomerProfileRequestDto("새 이름", "010-9876-5432", "JAVA");
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/consultant/customers/10/profile")
                .with(authentication(login("ROLE_CONSULTANT"))).contentType("application/json")
                .content("""
                        {"name":"새 이름","phone":"010-9876-5432","interestCourse":"JAVA","counselorId":999}
                        """))
                .andExpect(status().isOk());
        verify(profileService).update(10L, "owner@example.com", request);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/consultant/customers/10/profile")
                .with(authentication(login("ROLE_CONSULTANT"))).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/consultant/customers/10/profile")
                .contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // 상담 기록 수정 작성자 및 권한 검증
    @Test
    void updateUsesAuthenticatedAuthorAndValidatesInputAndRoles() throws Exception {
        var request = new com.project.crm.domain.activity.dto.CreateActivityLogRequestDto(
                "PHONE", "COMPLETED", "수정 내용", null);
        String body = """
                {"consultType":"PHONE","activityResult":"COMPLETED","content":"수정 내용",
                 "counselorId":999,"createdBy":"SYSTEM"}
                """;
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/consultant/customers/10/activities/42")
                .with(authentication(login("ROLE_CONSULTANT"))).contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        verify(activityLogService).update(10L, 42L, "owner@example.com", request);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/consultant/customers/10/activities/42")
                .with(authentication(login("ROLE_CONSULTANT"))).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/consultant/customers/10/activities/42")
                .contentType("application/json").content(body)).andExpect(status().isUnauthorized());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/consultant/customers/10/activities/42")
                .with(authentication(login("ROLE_ADMIN"))).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
    }

    // 수정 권한 거부 응답 검증
    @Test
    void propagatesUpdatePermissionDenial() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN))
                .when(activityLogService).update(org.mockito.ArgumentMatchers.eq(10L), org.mockito.ArgumentMatchers.eq(42L),
                        org.mockito.ArgumentMatchers.eq("owner@example.com"), org.mockito.ArgumentMatchers.any());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/consultant/customers/10/activities/42")
                .with(authentication(login("ROLE_CONSULTANT"))).contentType("application/json")
                .content("""
                        {"consultType":"PHONE","activityResult":"COMPLETED","content":"수정 내용"}
                        """))
                .andExpect(status().isForbidden());
    }

    // 상담 기록 생성 인증 및 입력값 검증
    @Test
    void createsUsingLoginAndRejectsInvalidInputAndRoles() throws Exception {
        var request = new com.project.crm.domain.activity.dto.CreateActivityLogRequestDto(
                "PHONE", "COMPLETED", "상담 내용", "다음 주 연락");
        given(activityLogService.create(10L, "owner@example.com", request)).willReturn(42L);
        String body = """
                {"consultType":"PHONE","activityResult":"COMPLETED","content":"상담 내용",
                 "nextAction":"다음 주 연락","counselorId":999,"createdBy":"SYSTEM"}
                """;
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/consultant/customers/10/activities")
                .with(authentication(login("ROLE_CONSULTANT")))
                .contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data").value(42));
        verify(activityLogService).create(10L, "owner@example.com", request);
        for (String invalid : List.of("{}", "{\"consultType\":\"PHONE\",\"activityResult\":\"COMPLETED\",\"content\":\"   \"}",
                "{\"consultType\":\"PHONE\",\"activityResult\":\"COMPLETED\",\"content\":\"내용\",\"nextAction\":\"" + "x".repeat(256) + "\"}")) {
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/consultant/customers/10/activities")
                    .with(authentication(login("ROLE_CONSULTANT"))).contentType("application/json").content(invalid))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/consultant/customers/10/activities")
                .contentType("application/json").content(body)).andExpect(status().isUnauthorized());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/consultant/customers/10/activities")
                .with(authentication(login("ROLE_ADMIN"))).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
    }

    // 로그인 상담사 기준 조회 검증
    @Test
    void derivesCounselorFromLoginAndIgnoresForgedCounselorParameter() throws Exception {
        given(userRepository.findByEmail("owner@example.com"))
                .willReturn(Optional.of(User.builder().userId(7L).build()));
        given(detailService.getDetail(10L, 7L)).willReturn(new ConsultantCustomerDetailResponseDto(
                10L, "김고객", "010-1234-5678", null, null, "JAVA", "WEB", "NEW",
                null, "담당 상담사", null, null,
                new ConsultantCustomerDetailResponseDto.Application(1L, "PM", "과정 문의", null)
        ));

        mockMvc.perform(get("/consultant/customers/10?counselorId=999")
                        .with(authentication(login("ROLE_CONSULTANT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.customerId").value(10))
                .andExpect(jsonPath("$.data.application.content").value("과정 문의"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
        verify(detailService).getDetail(10L, 7L);
    }

    // 비회원 및 관리자 조회 거부 검증
    @Test
    void blocksAnonymousAndAdminBeforeReadingCustomerData() throws Exception {
        mockMvc.perform(get("/consultant/customers/10")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/consultant/customers/10")
                        .with(authentication(login("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(detailService, userRepository);
    }

    // 담당 고객 조회 권한 거부 검증
    @Test
    void propagatesOwnershipDenial() throws Exception {
        given(userRepository.findByEmail("owner@example.com"))
                .willReturn(Optional.of(User.builder().userId(7L).build()));
        given(detailService.getDetail(10L, 7L))
                .willThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));
        mockMvc.perform(get("/consultant/customers/10")
                        .with(authentication(login("ROLE_CONSULTANT"))))
                .andExpect(status().isForbidden());
    }

    // 삭제된 사용자 요청 거부 검증
    @Test
    void rejectsLoginWhoseUserNoLongerExists() throws Exception {
        given(userRepository.findByEmail("owner@example.com")).willReturn(Optional.empty());
        mockMvc.perform(get("/consultant/customers/10")
                        .with(authentication(login("ROLE_CONSULTANT"))))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(detailService);
    }

    // 인증 상담사 기준 이력 페이지 응답 검증
    @Test
    void historyUsesAuthenticatedCounselorAndReturnsPageMetadata() throws Exception {
        given(userRepository.findByEmail("owner@example.com"))
                .willReturn(Optional.of(User.builder().userId(7L).build()));
        given(detailService.getHistory(10L, 7L, 1)).willReturn(new ActivityLogPageResponseDto(
                List.of(new ActivityLogPageResponseDto.Entry(3L, "SYSTEM", null, null,
                        "RECEIVED", "PM", "신청 내용", null, null, null, false)), 1, 5, 6, 2));
        mockMvc.perform(get("/consultant/customers/10/activities?page=1&size=100&counselorId=999&sort=activityId,asc")
                        .with(authentication(login("ROLE_CONSULTANT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.number").value(1))
                .andExpect(jsonPath("$.data.size").value(5))
                .andExpect(jsonPath("$.data.totalElements").value(6))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.content[0].content").value("신청 내용"))
                .andExpect(jsonPath("$.data.content[0].counselor").doesNotExist());
        verify(detailService).getHistory(10L, 7L, 1);
    }

    // 이력 기본 페이지 및 잘못된 페이지 검증
    @Test
    void historyDefaultsToFirstPageAndRejectsMalformedPage() throws Exception {
        given(userRepository.findByEmail("owner@example.com"))
                .willReturn(Optional.of(User.builder().userId(7L).build()));
        given(detailService.getHistory(10L, 7L, 0))
                .willReturn(new ActivityLogPageResponseDto(List.of(), 0, 5, 0, 0));
        mockMvc.perform(get("/consultant/customers/10/activities")
                        .with(authentication(login("ROLE_CONSULTANT"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty());
        mockMvc.perform(get("/consultant/customers/10/activities?page=abc")
                        .with(authentication(login("ROLE_CONSULTANT"))))
                .andExpect(status().isBadRequest());
        given(detailService.getHistory(10L, 7L, -1))
                .willThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST));
        mockMvc.perform(get("/consultant/customers/10/activities?page=-1")
                        .with(authentication(login("ROLE_CONSULTANT"))))
                .andExpect(status().isBadRequest());
    }

    // 이력 조회 권한 제한 검증
    @Test
    void historyBlocksAnonymousAdminMissingUserAndWrongOwner() throws Exception {
        mockMvc.perform(get("/consultant/customers/10/activities")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/consultant/customers/10/activities")
                        .with(authentication(login("ROLE_ADMIN")))).andExpect(status().isForbidden());
        verifyNoInteractions(detailService, userRepository);
        given(userRepository.findByEmail("owner@example.com")).willReturn(Optional.empty());
        mockMvc.perform(get("/consultant/customers/10/activities")
                        .with(authentication(login("ROLE_CONSULTANT")))).andExpect(status().isUnauthorized());
        given(userRepository.findByEmail("owner@example.com"))
                .willReturn(Optional.of(User.builder().userId(7L).build()));
        given(detailService.getHistory(10L, 7L, 0))
                .willThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));
        mockMvc.perform(get("/consultant/customers/10/activities")
                        .with(authentication(login("ROLE_CONSULTANT")))).andExpect(status().isForbidden());
    }

    // 로그인 테스트 준비
    private UsernamePasswordAuthenticationToken login(String role) {
        return new UsernamePasswordAuthenticationToken("owner@example.com", null,
                List.of(new SimpleGrantedAuthority(role)));
    }
}

