// 담당 고객 상태 및 태그 수정 요청 DTO
package com.project.crm.domain.customer.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateConsultantCustomerRequestDto {

    private String status;
    private String customerTag;
}
