package com.usedcar.trade.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

@Data
public class CarCreateRequest {
    @NotBlank(message = "标题不能为空")
    private String title;

    @NotBlank(message = "品牌不能为空")
    private String brand;

    @NotBlank(message = "车型不能为空")
    private String model;

    @NotNull(message = "上牌年份不能为空")
    @Min(value = 2005, message = "上牌年份过小")
    @Max(value = 2026, message = "上牌年份过大")
    private Integer regYear;

    @NotNull(message = "里程不能为空")
    @Min(value = 0, message = "里程不能小于0")
    @Max(value = 500000, message = "里程异常")
    private Integer mileage;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.1", message = "价格必须大于0")
    private BigDecimal price;

    @NotBlank(message = "变速箱不能为空")
    private String gearbox;

    @NotBlank(message = "燃油类型不能为空")
    private String fuelType;

    @NotBlank(message = "城市不能为空")
    private String city;

    @NotBlank(message = "颜色不能为空")
    private String color;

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
