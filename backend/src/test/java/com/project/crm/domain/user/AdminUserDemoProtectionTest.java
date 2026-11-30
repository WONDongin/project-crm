// 체험 환경 계정 관리 제한 테스트
package com.project.crm.domain.user;

import com.project.crm.domain.user.dto.AdminUserRequestDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.assertj.core.api.ThrowableAssert;
import static org.assertj.core.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.demo.account-management-read-only=true"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.ANY
)
@Import({
        AdminUserService.class,
        AdminUserDemoProtectionTest.PasswordConfig.class
})
class AdminUserDemoProtectionTest {

    @TestConfiguration
    static class PasswordConfig {

        // 테스트 비밀번호 인코더 설정
        @Bean
        BCryptPasswordEncoder passwords() {
            return new BCryptPasswordEncoder();
        }
    }

    @Autowired
    TestEntityManager em;

    @Autowired
    AdminUserService service;

    private User admin;
    private User consultant;

    // 테스트용 관리자·상담사 계정 생성
    @BeforeEach
    void setup() {
        admin = em.persistAndFlush(User.builder()
                .name("관리자")
                .email("admin@example.com")
                .password("hash")
                .roles("ROLE_ADMIN")
                .specialty("BACKEND")
                .status("ACTIVE")
                .build());

        consultant = em.persistAndFlush(User.builder()
                .name("상담사")
                .email("consultant@example.com")
                .password("hash")
                .roles("ROLE_CONSULTANT")
                .specialty("BACKEND")
                .status("ACTIVE")
                .build());
    }

    // 사용자 목록 조회 및 제한 설정 응답 검증
    @Test
    void allowsUserListInDemoMode() {
        var result = service.list(
                admin.getEmail(), "", "", "", 0, 10
        );

        assertThat(result.totalElements()).isEqualTo(2);
        assertThat(result.accountManagementReadOnly()).isTrue();
    }

    // 체험 환경 계정 생성 차단 검증
    @Test
    void blocksAccountCreationInDemoMode() {
        var request = new AdminUserRequestDto.Create(
                "new@example.com",
                "신규 상담사",
                "sample123!",
                "ROLE_CONSULTANT",
                "BACKEND",
                "ACTIVE",
                null
        );

        assertForbidden(() ->
                service.create(admin.getEmail(), request)
        );
    }

    // 체험 환경 계정 수정 차단 검증
    @Test
    void blocksAccountUpdateInDemoMode() {
        var request = new AdminUserRequestDto.Update(
                consultant.getEmail(),
                "변경된 상담사",
                "ROLE_CONSULTANT",
                "BACKEND",
                "ACTIVE",
                null
        );

        assertForbidden(() ->
                service.update(
                        consultant.getUserId(),
                        admin.getEmail(),
                        request
                )
        );

        assertThat(consultant.getName()).isEqualTo("상담사");
    }

    // 체험 환경 비밀번호 초기화 차단 검증
    @Test
    void blocksPasswordResetInDemoMode() {
        assertForbidden(() ->
                service.resetPassword(
                        admin.getUserId(),
                        admin.getEmail(),
                        "sample123!"
                )
        );

        assertThat(admin.getPassword()).isEqualTo("hash");
    }

    // 403 Forbidden 응답 검증
    private void assertForbidden(
            ThrowableAssert.ThrowingCallable operation
    ) {
        assertThatThrownBy(operation)
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        exception -> assertThat(
                                exception.getStatusCode().value()
                        ).isEqualTo(403)
                );
    }
}