// 첨부파일 메타데이터 접근 리포지토리
package com.project.crm.domain.file;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FileRepository extends JpaRepository<FileMeta, Long> {
    // 그룹별 활성 첨부파일 정렬 조회
    List<FileMeta> findByFileUploadNoAndFileCategoryAndDelYnOrderByFileIdAsc(Long group, String category, String delYn);
    // 그룹별 첨부파일 수 조회
    long countByFileUploadNoAndFileCategoryAndDelYn(Long group, String category, String delYn);
    // 그룹 내 지정 첨부파일 조회
    Optional<FileMeta> findByFileIdAndFileUploadNoAndFileCategoryAndDelYn(Long id, Long group, String category, String delYn);
    // 첨부파일 그룹 존재 여부 확인
    boolean existsByFileUploadNo(Long group);
}
