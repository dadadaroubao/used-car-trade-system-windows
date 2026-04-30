package com.usedcar.trade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InquiryCreateRequest {
    @NotNull(message = "车辆不能为空")
    private Long carId;

    @NotBlank(message = "咨询内容不能为空")
    private String message;
}
