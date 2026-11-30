// 공통 코드 데이터 접근 리포지토리
package com.project.crm.domain.code;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// 코드 조회/관리 Repository
@Repository
public interface CodeRepository extends JpaRepository<Code, CodeId> {
    // 그룹 및 사용 여부 기준 코드 정렬 조회
    List<Code> findByCodeGroupAndUseYnOrderByOrderNoAsc(
            String codeGroup,
            String useYn
    );

    // 지정 공통 코드 사용 여부 확인
    boolean existsByCodeGroupAndCodeValAndUseYn(
            String codeGroup,
            String codeVal,
            String useYn
    );
}
