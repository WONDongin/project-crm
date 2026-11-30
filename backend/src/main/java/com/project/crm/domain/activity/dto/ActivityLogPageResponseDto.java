// 상담 이력 페이징 응답 DTO
package com.project.crm.domain.activity.dto;

import com.project.crm.domain.activity.ActivityLog;
import org.springframework.data.domain.Page;
import java.time.LocalDateTime;
import java.util.List;

public record ActivityLogPageResponseDto(
        List<Entry> content, int number, int size, long totalElements, int totalPages
) {
    // 상담 이력 페이지 응답 변환
    public static ActivityLogPageResponseDto from(Page<ActivityLog> page, Long counselorId) {
        return new ActivityLogPageResponseDto(page.getContent().stream().map(log -> Entry.from(log, counselorId)).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    public record Entry(
            Long activityId, String createdBy, String counselorName, String consultType,
            String activityResult, String preferredTime, String content, String nextAction,
            LocalDateTime createdAt, LocalDateTime updatedAt, boolean editable
    ) {
        // 상담 기록 항목 응답 변환
        static Entry from(ActivityLog log, Long counselorId) {
            return new Entry(log.getActivityId(), log.getCreatedBy(),
                    log.getCounselor() == null ? null : log.getCounselor().getName(),
                    log.getConsultType(), log.getActivityResult(), log.getPreferredTime(),
                    log.getContent(), log.getNextAction(), log.getCreatedAt(), log.getUpdatedAt(),
                    "CONSULTANT".equals(log.getCreatedBy()) && log.getCounselor() != null
                            && counselorId.equals(log.getCounselor().getUserId()));
        }
    }
}
