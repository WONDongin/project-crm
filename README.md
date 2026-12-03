# 🖥️ DIHS CRM [![CRM CI](https://github.com/WONDongin/project-crm/actions/workflows/ci.yml/badge.svg)](https://github.com/WONDongin/project-crm/actions/workflows/ci.yml)

교육 상담 신청부터 담당 상담사 배정, 상담 이력 관리와 수강 전환까지 지원하는 **2인 협업 CRM 프로젝트**입니다.

**비회원 상담 신청과 관리자·상담사 체험 계정**을 지원합니다. <Br>
가상 데이터로 체험해 주세요. 서버 절전 모드 해제 시 최초 연결에 시간이 걸릴 수 있습니다.

[DIHS CRM 서비스 체험하기](https://dihs-crm.vercel.app/)

<br>

### 📌 상담 처리 흐름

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

### 📌 주요 기능

<table>
  <thead>
    <tr>
      <th width="145" align="center">사용자</th>
      <th width="654" align="left">주요 기능</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td align="center"><strong>비회원</strong></td>
      <td>상담 신청</td>
    </tr>
    <tr>
      <td align="center"><strong>관리자</strong></td>
      <td>고객 현황 대시보드, 담당 상담사 배정·변경·해제, 미배정 고객 일괄 배정<br>상담사 계정 관리, 신청·미배정·미상담 알림</td>
    </tr>
    <tr>
      <td align="center"><strong>상담사</strong></td>
      <td>담당 고객 검색·필터·페이징, 고객 정보·상태·태그 수정<br>상담 기록 등록·수정, 첨부파일 관리, 배정·미상담 알림</td>
    </tr>
  </tbody>
</table>

- 관리자와 상담사 화면에서 읽지 않은 알림을 표시하고 개별·전체 삭제할 수 있습니다.<Br> 배정, 기록 저장 등 작업 결과는 공통 팝업으로 안내합니다.
- 공개 체험 환경에서는 계정 생성·수정·비밀번호 초기화를 제한합니다.

<Br>

### 📌 담당 핵심 파트

> 고객 접수와 담당자 배정, 상담 지연 알림을 구현하고 역할별 접근 권한과 고객 목록 조회를 개선했습니다.

#### 1) 고객 일괄 배정과 동시성 제어

여러 관리자가 같은 미배정 고객을 선택해도 한 요청만 먼저 배정하도록 구현했습니다.

- **잠금 순서 통일** — `PESSIMISTIC_WRITE`로 사용자 행을 먼저 잠그고, 고객 행은 ID 오름차순으로 잠급니다.
- **충돌 처리** — 잠금 획득 후 배정 상태를 다시 확인합니다. 이미 배정된 고객이 하나라도 있으면 <br> `409 Conflict`를 반환해 요청 전체를 취소
- **트랜잭션 처리** — 고객 배정, 신청 이력 연결, 배정 알림 생성을 한 트랜잭션에서 처리

[배정 서비스](backend/src/main/java/com/project/crm/domain/customer/AdminCustomerAssignmentService.java) · [동시 요청 통합 테스트](backend/src/test/java/com/project/crm/domain/customer/BulkCustomerAssignmentIntegrationTest.java)

<Br>

#### 2) 미배정·미상담 고객 자동 알림

`@Scheduled`로 **24시간 이상 미배정된 고객**은 관리자에게, **배정 또는  <br>
최근 상담 이후 3일 이상 새 상담 기록이 없는 고객**은 담당 상담사와 관리자에게 알리도록 구현했습니다.

- **중복 생성 방지** — 최근 배정 알림 ID와 상담 기준 시각으로 미상담 이벤트 키를 생성합니다. 수신자·고객·알림 유형·이벤트 키 조합으로 기존 알림을 확인하고, 엔티티에도 같은 조합으로 복합 `UNIQUE` 제약을 정의
- **삭제 처리** — `deleted_at`을 기록해 목록에서 숨기고, 삭제 이력을 유지해 같은 기간에 알림이 다시 생성되는 것을 막습니다.

[알림 서비스](backend/src/main/java/com/project/crm/domain/notification/NotificationService.java) · [스케줄러](backend/src/main/java/com/project/crm/scheduler/NotificationScheduler.java)

<br>

#### 3) 인증과 담당 고객 접근 제어

JWT를 **HttpOnly 쿠키**로 전달하고, 서버에서 역할과 담당 고객을 확인하도록 구현했습니다.

- **고객·기록 접근 검증** — 상담사는 현재 담당 고객만 조회할 수 있고, 상담 기록을 수정할 때는 작성자도 검증
- **기존 인증 무효화** — 요청마다 계정의 활성 상태·역할·인증 버전을 확인합니다. 비밀번호 초기화나 이메일·역할·상태 변경 시 인증 버전을 갱신

[JWT 검증](backend/src/main/java/com/project/crm/config/security/JwtFilter.java) · [상담 기록 권한](backend/src/main/java/com/project/crm/domain/activity/ConsultantActivityLogService.java)

<br>

#### 4) 고객 목록 조회와 일괄 배정 쿼리 개선

- **서버 페이징** — 고객 목록과 상담 이력을 요청한 페이지 단위로 조회
- **N+1 방지** — 고객 목록을 조회할 때 `@EntityGraph`로 담당 상담사를 함께 불러옵니다.
- **일괄 조회** — 배정 대상 고객과 미배정 신청 이력을 각각 `IN` 조건으로 한 번에 조회

[고객 저장소](backend/src/main/java/com/project/crm/domain/customer/CustomerRepository.java)

<Br>

#### 5) 고객 정보와 상담 이력 분리

`Customer`에는 현재 고객 정보·상태·담당자를, `ActivityLog`에는 신청과 상담 이력을 저장하도록 구성

- **기존 고객 식별** : 정규화한 전화번호와 생년월일로 기존 고객을 찾습니다.
- **재신청 처리** : 기존 고객에 새 신청 이력을 추가, 신규 고객 생성과 신청 이력 저장은 한 트랜잭션으로 처리

[상담 신청 코드](backend/src/main/java/com/project/crm/domain/customer/CustomerService.java)

<Br>

### 📌 기술 스택 및 배포

<table>
  <thead>
    <tr>
      <th width="134" align="center">구분</th>
      <th width="485" align="left">기술</th>
      <th width="180" align="left">배포·실행 환경</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td align="center"><strong>Frontend</strong></td>
      <td>Next.js 16 (App Router), React 19, TypeScript, Axios, Zustand, CSS Modules</td>
      <td>Vercel</td>
    </tr>
    <tr>
      <td align="center"><strong>Backend</strong></td>
      <td>Java 17, Spring Boot 3.5.10, Spring Data JPA, Spring Security, Gradle</td>
      <td>Render · Docker</td>
    </tr>
    <tr>
      <td align="center"><strong>Database</strong></td>
      <td>PostgreSQL, 테스트용 H2</td>
      <td>Neon</td>
    </tr>
    <tr>
      <td align="center"><strong>Test · CI</strong></td>
      <td>JUnit 5, MockMvc, Mockito, GitHub Actions</td>
      <td><code>dev</code>·<code>main</code> 대상 PR</td>
    </tr>
  </tbody>
</table>

#### 서비스 아키텍처

```mermaid
flowchart TD
    Browser["사용자 브라우저"]
    Front["Vercel · Next.js<br/>프론트엔드 및 API 프록시"]
    Back["Render · Spring Boot<br/>백엔드 API · Docker"]
    DB[("Neon · PostgreSQL<br/>고객·상담 데이터")]

    Browser -->|"화면·API 요청"| Front
    Front -->|"API 요청 전달"| Back
    Back -->|"데이터 조회·저장"| DB

    Main["GitHub main 브랜치"] -.->|"Production 배포"| Front
    Dev["GitHub dev 브랜치"] -.->|"Preview 배포"| Front
```


### 📌 테스트 및 CI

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
