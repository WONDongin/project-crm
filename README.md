# DIHS CRM [![CRM CI](https://github.com/WONDongin/project-crm/actions/workflows/ci.yml/badge.svg)](https://github.com/WONDongin/project-crm/actions/workflows/ci.yml)

교육 상담 신청부터 담당 상담사 배정, 상담 이력 관리와 수강 전환까지 지원하는 **2인 협업 CRM 프로젝트**입니다.

[DIHS CRM 서비스 체험하기](https://dihs-crm.vercel.app/)

비회원 상담 신청과 관리자·상담사 체험 계정을 지원합니다. 가상 데이터로 체험해 주세요. 서버 절전 모드 해제 시 최초 연결에 시간이 걸릴 수 있습니다.

## 상담 처리 흐름

```mermaid
flowchart TD
    Apply["비회원 상담 신청"] --> Identity{"전화번호·생년월일로 고객 확인"}
    Identity -->|신규| New["고객 생성 · NEW"]
    Identity -->|기존| Existing["기존 고객 연결"]
    New --> Receipt["신청 이력 저장 · 관리자에게 알림"]
    Existing --> Receipt
    Receipt --> Assignment["관리자 담당자 배정 · 상담사에게 알림"]
    Assignment --> Consult["상담 이력 기록 · 고객 상태 관리"]
```

## 주요 기능

| 사용자 | 기능 |
| --- | --- |
| 비회원 | 상담 신청 및 신청 이력 접수 |
| 관리자 | 고객 현황 대시보드, 담당 상담사 개별 배정·변경·해제 및 미배정 고객 일괄 배정, 상담사 계정 관리, 신청·미배정·미상담 알림 |
| 상담사 | 담당 고객 검색·필터·페이징, 고객 정보·상태·태그 수정, 상담 기록 등록·수정, 첨부파일 관리, 배정·미상담 알림 |

- 관리자와 상담사 화면에서 읽지 않은 알림을 표시하고 개별·전체 삭제할 수 있습니다. 배정, 기록 저장 등 작업 결과는 공통 팝업으로 안내합니다.
- 공개 체험 환경에서는 계정 생성·수정·비밀번호 초기화를 제한합니다.

## 핵심 백엔드 설계

| 주제 | 구현 |
| --- | --- |
| 고객과 상담 이력 분리 | `Customer`에 고객 정보·상태·담당자를, `ActivityLog`에 신청·상담 이력을 저장합니다. 전화번호를 정규화하고 생년월일과 함께 기존 고객을 식별합니다. 재신청은 기존 고객에게 새 이력으로 누적합니다. [상담 신청 코드](backend/src/main/java/com/project/crm/domain/customer/CustomerService.java) |
| 일괄 배정의 동시성 제어 | `PESSIMISTIC_WRITE`로 사용자 → 고객 순서에 따라 잠그고, 고객 행은 ID 오름차순으로 조회합니다. 잠금 획득 후 이미 배정된 고객이 하나라도 있으면 `409 Conflict`로 요청 전체를 거절합니다. 고객 배정·신청 이력 연결·배정 알림 생성은 한 트랜잭션에서 처리합니다. [배정 서비스](backend/src/main/java/com/project/crm/domain/customer/AdminCustomerAssignmentService.java) |
| 미배정·미상담 알림 | `@Scheduled`로 24시간 이상 미배정된 고객은 관리자에게, 배정 후 상담 기록이 3일 이상 없는 고객은 담당 상담사와 관리자에게 알립니다. 미상담 알림 키는 최근 배정 알림 ID와 상담 기준 시각으로 구성합니다. 수신자·고객·알림 유형·이벤트 키 복합 `UNIQUE` 제약을 엔티티에 정의하고, 삭제 시 `deleted_at`을 기록해 같은 알림이 다시 생성되는 것을 방지합니다. [알림 서비스](backend/src/main/java/com/project/crm/domain/notification/NotificationService.java) · [스케줄러](backend/src/main/java/com/project/crm/scheduler/NotificationScheduler.java) |
| 인증·접근 제어 | JWT를 HttpOnly 쿠키로 전달하고 요청마다 계정 활성 상태·역할·인증 버전을 검증합니다. 상담사는 현재 담당 고객에만 접근할 수 있고 본인이 작성한 상담 기록만 수정할 수 있습니다. 비밀번호 초기화 또는 이메일·역할·상태 변경 시 기존 토큰을 무효화합니다. [JWT 검증](backend/src/main/java/com/project/crm/config/security/JwtFilter.java) · [상담 기록 권한](backend/src/main/java/com/project/crm/domain/activity/ConsultantActivityLogService.java) |
| 조회 최적화 | 고객 목록과 상담 이력에 서버 페이징을 적용했습니다. 고객 목록은 `@EntityGraph`로 담당 상담사를 함께 조회해 N+1을 방지하고, 일괄 배정 시 고객과 미배정 신청 이력을 각각 `IN` 조건으로 조회합니다. [고객 저장소](backend/src/main/java/com/project/crm/domain/customer/CustomerRepository.java) |

## 기술 스택 및 배포

| 구분 | 기술 | 배포 |
| --- | --- | --- |
| Frontend | Next.js 16 (App Router), React 19, TypeScript, Axios, Zustand, CSS Modules | Vercel |
| Backend | Java 17, Spring Boot 3.5.10, Spring Data JPA, Spring Security, Gradle | Render · Docker |
| Database | PostgreSQL, 테스트용 H2 | Neon |
| Test · CI | JUnit 5, MockMvc, Mockito, GitHub Actions | `dev`·`main` 대상 PR |

브라우저 요청은 Next.js API 프록시를 거쳐 Render 백엔드에 전달되며, 고객·상담 데이터는 Neon PostgreSQL에 저장됩니다. Vercel은 `main`을 Production으로, `dev`를 Preview로 배포합니다.

## 테스트 및 CI

- GitHub Actions에서 백엔드 테스트·빌드와 프론트엔드 린트·타입 검사·빌드를 실행합니다. [CI 워크플로](https://github.com/WONDongin/project-crm/actions/workflows/ci.yml)
- 겹치는 일괄 배정 요청 중 한 건만 성공하고 충돌한 요청에는 부분 배정이 생기지 않는지 확인합니다. [일괄 배정 통합 테스트](backend/src/test/java/com/project/crm/domain/customer/BulkCustomerAssignmentIntegrationTest.java)
- 알림 유형별 수신자와 시간 조건, 삭제한 알림의 재생성 방지, 다른 수신자의 삭제 요청 차단을 확인합니다. [알림 통합 테스트](backend/src/test/java/com/project/crm/domain/notification/NotificationIntegrationTest.java)

<details>
<summary>로컬 검사 명령</summary>

백엔드 (Java 17, H2 기반 테스트):

```bash
cd backend
bash ./gradlew clean build
# Windows PowerShell: .\gradlew.bat clean build
```

프론트엔드 (Node.js 22):

```bash
cd frontend/crm-next
npm ci
npm run lint
npm run typecheck
npm run build
```

자동 테스트는 H2에서 실행됩니다. 운영 PostgreSQL 동작은 별도 환경에서 확인합니다. 프론트엔드 빌드에는 Google Fonts를 다운로드할 수 있는 외부 연결이 필요합니다.

</details>
