// CRM 백엔드 애플리케이션 진입점
package com.project.crm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CrmBackendApplication {

    // 스프링 부트 애플리케이션 실행
    public static void main(String[] args) {
        SpringApplication.run(CrmBackendApplication.class, args);
    }

}
