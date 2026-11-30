// 고객 정보 수정 및 첨부파일 통합 테스트
package com.project.crm.domain.file;

import com.project.crm.domain.activity.*;
import com.project.crm.domain.code.Code;
import com.project.crm.domain.customer.*;
import com.project.crm.domain.customer.dto.UpdateCustomerProfileRequestDto;
import com.project.crm.domain.user.User;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.*;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.assertj.core.api.Assertions.*;

@DataJpaTest(properties={"spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"})
@AutoConfigureTestDatabase(replace=AutoConfigureTestDatabase.Replace.ANY)
@Import({FileService.class, AttachmentStorage.class, CustomerProfileService.class})
class CustomerProfileAttachmentIntegrationTest {
    @TempDir static Path directory;
    // 테스트 파일 저장 경로 설정
    @DynamicPropertySource static void storageProperties(DynamicPropertyRegistry properties) {
        properties.add("app.attachments.dir", () -> directory.toString());
    }
    @Autowired TestEntityManager em;
    @Autowired FileService files;
    @Autowired FileRepository repository;
    @Autowired CustomerProfileService profiles;
    User owner, other; Customer customer; ActivityLog log, receipt;
    final byte[] pdf = "%PDF-1.7\n%%EOF".getBytes();
    // 통합 테스트 데이터 준비
    @BeforeEach void setup() {
        owner=user("owner@example.com"); other=user("other@example.com");
        customer=em.persistAndFlush(Customer.builder().name("원래 이름").phone("010-1234-5678")
                .birthDate(LocalDate.of(1997,12,28)).interestCourse("JAVA").leadSource("WEB")
                .status("IN_PROGRESS").lastActivityAt(LocalDateTime.of(2026,11,1,10,0)).counselor(owner).build());
        log=em.persistAndFlush(ActivityLog.builder().customer(customer).counselor(owner).createdBy("CONSULTANT")
                .activityResult("COMPLETED").content("상담 원문").build());
        receipt=em.persistAndFlush(ActivityLog.builder().customer(customer).counselor(owner).createdBy("SYSTEM")
                .activityResult("RECEIVED").content("신청 원문").build());
        var code=new Code();code.setCodeGroup("INTEREST_COURSE");code.setCodeVal("SPRING");code.setCodeNm("스프링");code.setDepth(0);code.setCreatedAt(LocalDateTime.now().withNano(0));code.setUseYn("Y");em.persistAndFlush(code);
    }
    // 허용된 고객 정보 수정 및 신청 원본 보존 검증
    @Test void profileChangesOnlyAllowedFieldsAndPreservesApplication() {
        profiles.update(customer.getCustomerId(), owner.getEmail(), new UpdateCustomerProfileRequestDto("새 이름", "010 9876 5432", "SPRING"));
        em.flush();em.clear();
        var saved=em.find(Customer.class,customer.getCustomerId());
        assertThat(saved.getName()).isEqualTo("새 이름");assertThat(saved.getPhone()).isEqualTo("01098765432");
        assertThat(saved.getInterestCourse()).isEqualTo("SPRING");assertThat(saved.getStatus()).isEqualTo("IN_PROGRESS");
        assertThat(saved.getCounselor().getUserId()).isEqualTo(owner.getUserId());
        assertThat(saved.getLastActivityAt()).isEqualTo(LocalDateTime.of(2026,11,1,10,0));
        assertThat(em.find(ActivityLog.class,receipt.getActivityId()).getContent()).isEqualTo("신청 원문");
    }
    // 중복 고객과 권한 및 비활성 코드 검증
    @Test void profileRejectsNormalizedDuplicateOtherOwnerAndInactiveCode() {
        em.persistAndFlush(Customer.builder().name("중복 고객").phone("010-9876-5432").birthDate(customer.getBirthDate())
                .interestCourse("JAVA").leadSource("WEB").status("NEW").build());
        assertStatus(409, () -> profiles.update(customer.getCustomerId(),owner.getEmail(),new UpdateCustomerProfileRequestDto("이름","01098765432","SPRING")));
        assertStatus(403, () -> profiles.update(customer.getCustomerId(),other.getEmail(),new UpdateCustomerProfileRequestDto("이름","01012345678","SPRING")));
        assertStatus(400, () -> profiles.update(customer.getCustomerId(),owner.getEmail(),new UpdateCustomerProfileRequestDto("이름","01012345678","MISSING")));
        profiles.update(customer.getCustomerId(),owner.getEmail(),new UpdateCustomerProfileRequestDto("이름","01012345678","SPRING")); // 자기 자신 제외
        customer.setCounselor(other);em.flush();em.clear();
        assertStatus(403, () -> profiles.update(customer.getCustomerId(),owner.getEmail(),new UpdateCustomerProfileRequestDto("이름","01012345678","SPRING")));
    }
    // 첨부파일 업로드 및 목록과 다운로드와 논리 삭제 검증
    @Test void uploadsListsDownloadsAndSoftDeletesWithoutChangingRecord() {
        Long id=files.upload(customer.getCustomerId(),log.getActivityId(),owner.getEmail(),upload());
        em.flush();em.clear();
        assertThat(files.list(customer.getCustomerId(),log.getActivityId(),owner.getEmail())).hasSize(1);
        var downloaded=files.download(customer.getCustomerId(),log.getActivityId(),id,owner.getEmail());
        assertThat(downloaded.bytes()).isEqualTo(pdf);assertThat(downloaded.name()).isEqualTo("상담.pdf");
        assertThat(downloaded.type()).isEqualTo("application/pdf");
        assertThat(em.find(ActivityLog.class,log.getActivityId()).getContent()).isEqualTo("상담 원문");
        files.delete(customer.getCustomerId(),log.getActivityId(),id,owner.getEmail());em.flush();em.clear();
        assertThat(repository.findById(id)).get().extracting(FileMeta::getDelYn).isEqualTo("Y");
        assertThat(files.list(customer.getCustomerId(),log.getActivityId(),owner.getEmail())).isEmpty();
        assertStatus(404,()->files.download(customer.getCustomerId(),log.getActivityId(),id,owner.getEmail()));
    }
    // 재배정 후 기존 작성자 첨부파일 접근 및 변경 권한 검증
    @Test void reassignmentAllowsNewOwnerToReadButNeitherCanChangeOldAuthorsFiles() {
        Long id=files.upload(customer.getCustomerId(),log.getActivityId(),owner.getEmail(),upload());
        customer.setCounselor(other);em.flush();em.clear();
        assertStatus(403,()->files.download(customer.getCustomerId(),log.getActivityId(),id,owner.getEmail()));
        assertThat(files.download(customer.getCustomerId(),log.getActivityId(),id,other.getEmail()).bytes()).isEqualTo(pdf);
        assertStatus(403,()->files.upload(customer.getCustomerId(),log.getActivityId(),other.getEmail(),upload()));
        assertStatus(403,()->files.delete(customer.getCustomerId(),log.getActivityId(),id,other.getEmail()));
        assertStatus(403,()->files.delete(customer.getCustomerId(),log.getActivityId(),id,owner.getEmail()));
    }
    // 시스템 기록 및 소속이 다른 기록과 파일 유효성 검증
    @Test void rejectsSystemWrongCustomerWrongRecordAndInvalidFiles() {
        assertStatus(403,()->files.upload(customer.getCustomerId(),receipt.getActivityId(),owner.getEmail(),upload()));
        assertStatus(403,()->files.list(Long.MAX_VALUE,log.getActivityId(),owner.getEmail()));
        assertStatus(404,()->files.list(customer.getCustomerId(),Long.MAX_VALUE,owner.getEmail()));
        Long id=files.upload(customer.getCustomerId(),log.getActivityId(),owner.getEmail(),upload());
        assertStatus(404,()->files.download(customer.getCustomerId(),receipt.getActivityId(),id,owner.getEmail()));
        assertStatus(400,()->files.upload(customer.getCustomerId(),log.getActivityId(),owner.getEmail(),new MockMultipartFile("file","fake.png","image/png",pdf)));
        assertStatus(413,()->files.upload(customer.getCustomerId(),log.getActivityId(),owner.getEmail(),new MockMultipartFile("file","large.pdf","application/pdf",new byte[10485761])));
        assertThat(repository.count()).isEqualTo(1);
    }
    // 첨부파일 개수 제한 및 활성 계정 검증
    @Test void enforcesTenFileLimitAndActiveAccount() {
        for(int i=0;i<10;i++)files.upload(customer.getCustomerId(),log.getActivityId(),owner.getEmail(),upload());
        assertStatus(409,()->files.upload(customer.getCustomerId(),log.getActivityId(),owner.getEmail(),upload()));
        owner.setStatus("INACTIVE");em.flush();
        assertStatus(403,()->files.list(customer.getCustomerId(),log.getActivityId(),owner.getEmail()));
    }
    // 기존 그룹 보존 및 삭제 파일 제외 검증
    @Test void preservesExistingGroupAndFiltersCategoryAndDeletedFiles() {
        log.setFileUploadNo(123456L);
        em.flush();
        Long id=files.upload(customer.getCustomerId(),log.getActivityId(),owner.getEmail(),upload());
        em.flush();em.clear();
        var saved=repository.findById(id).orElseThrow();
        assertThat(saved.getFileUploadNo()).isEqualTo(123456L);
        assertThat(saved.getFileCategory()).isEqualTo("activity_logs");
        assertThat(saved.getSavedName()).isNotEqualTo(saved.getOriginalName());
        assertThat(em.find(ActivityLog.class,log.getActivityId()).getFileUploadNo()).isEqualTo(123456L);
        var unrelated=em.persistAndFlush(FileMeta.builder().fileUploadNo(123456L).fileCategory("other_table")
                .originalName("private.pdf").savedName("private").filePath(".").sizeBytes(10)
                .delYn("N").uploadedAt(LocalDateTime.now()).build());
        assertThat(files.list(customer.getCustomerId(),log.getActivityId(),owner.getEmail()))
                .extracting(FileService.Attachment::fileId).containsExactly(id);
        assertStatus(404,()->files.download(customer.getCustomerId(),log.getActivityId(),unrelated.getFileId(),owner.getEmail()));
        files.delete(customer.getCustomerId(),log.getActivityId(),id,owner.getEmail());
        em.flush();
        assertThat(files.list(customer.getCustomerId(),log.getActivityId(),owner.getEmail())).isEmpty();
        assertThat(java.nio.file.Files.exists(directory.resolve(saved.getSavedName()))).isTrue();
    }
    // 테스트 첨부파일 업로드
    private MockMultipartFile upload(){return new MockMultipartFile("file","상담.pdf","application/pdf",pdf);}
    // 테스트 사용자 생성
    private User user(String email){return em.persistAndFlush(User.builder().email(email).password("hash").name(email).roles("ROLE_CONSULTANT").specialty("BACKEND").status("ACTIVE").build());}
    // 요청 실패 상태 확인
    private void assertStatus(int status, org.assertj.core.api.ThrowableAssert.ThrowingCallable action){
        assertThatThrownBy(action).isInstanceOfSatisfying(ResponseStatusException.class,e->assertThat(e.getStatusCode().value()).isEqualTo(status));
    }
}
