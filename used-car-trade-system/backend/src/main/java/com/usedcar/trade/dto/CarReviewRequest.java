package com.usedcar.trade.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CarReviewRequest {
    private boolean approved;

    @NotBlank(message = "审核意见不能为空")
    private String comment;
}
