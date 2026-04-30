package com.usedcar.trade.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

@Data
public class CarUpdateRequest {
    @NotBlank(message = "标题不能为空")
    private String title;

    @NotNull(message = "里程不能为空")
    private Integer mileage;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.1", message = "价格必须大于0")
    private BigDecimal price;

    @NotBlank(message = "描述不能为空")
    private String description;

    @NotBlank(message = "车况信息不能为空")
    private String conditionInfo;

    @NotBlank(message = "联系方式不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "联系电话格式不正确")
    private String contactPhone;

    @NotEmpty(message = "请至少上传一张图片")
    private List<String> imageUrls;
}
