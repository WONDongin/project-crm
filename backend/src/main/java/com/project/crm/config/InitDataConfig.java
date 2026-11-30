// 애플리케이션 시작 시 초기 데이터 설정
package com.project.crm.config;


import com.project.crm.domain.user.User;

import com.project.crm.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
@Profile("local")
@RequiredArgsConstructor
public class InitDataConfig implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    @Value("${init.admin.password}")
    private String adminPassword;

    // 시작 시 초기 데이터 확인 및 등록
    @Override
    public void run(String... args) throws Exception {

        if (userRepository.findByEmail("admin@gmail.com").isEmpty()) {

            User admin = new User();
            admin.setEmail("admin@gmail.com");
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setName("관리자");
            admin.setRoles("ROLE_ADMIN");
            admin.setSpecialty("ALL");
            admin.setStatus("ACTIVE");

            userRepository.save(admin);

            System.out.println("관리자 계정 생성 완료");
        }

        if (userRepository.findByEmail("cons@gmail.com").isEmpty()) {

            User consultant = new User();
            consultant.setEmail("cons@gmail.com");
            consultant.setPassword(passwordEncoder.encode("cons000!"));
            consultant.setName("원예슬");
            consultant.setRoles("ROLE_CONSULTANT");
            consultant.setSpecialty("BACKEND");
            consultant.setStatus("ACTIVE");

            userRepository.save(consultant);

            System.out.println("상담사 계정 생성 완료");
        }
    }
}
