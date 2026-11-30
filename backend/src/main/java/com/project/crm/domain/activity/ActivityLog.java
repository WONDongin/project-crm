// 상담 신청 및 상담 기록 엔티티
package com.project.crm.domain.activity;

import com.project.crm.domain.customer.Customer;
import com.project.crm.domain.user.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

// 상담 기록 엔티티
@Entity
@Table(name = "activity_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "activity_id")
    private Long activityId;

    // 고객
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    // 상담사
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counselor_id")
    private User counselor;

    // 생성 주체
    @Column(name = "created_by", nullable = false, length = 20)
    @Builder.Default
    private String createdBy = "SYSTEM";

    // 상담 유형
    @Column(name = "consult_type", length = 20)
    private String consultType;

    // 상담 희망 시간
    @Column(name = "preferred_time", length = 20)
    private String preferredTime;
    
    // 상담 결과
    @Column(name = "activity_result", nullable = false, length = 20)
    @Builder.Default
    private String activityResult = "RECEIVED";

    // 상담 내용
    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    // 다음 액션
    @Column(name = "next_action", length = 255)
    private String nextAction;

    // 첨부파일 번호
    @Column(name = "file_upload_no")
    private Long fileUploadNo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // 상담 기록 생성 시각 초기화
    @PrePersist
    void initializeCreatedAt() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    @Column(name = "updated_at", insertable = false)
    private LocalDateTime updatedAt;
}