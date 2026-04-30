package com.usedcar.trade.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PricePredictRequest {
    @NotBlank(message = "品牌不能为空")
    private String brand;

    @NotBlank(message = "车型不能为空")
    private String model;

    @NotNull(message = "上牌年份不能为空")
    @Min(value = 2005, message = "年份过小")
    @Max(value = 2026, message = "年份过大")
    private Integer regYear;

    @NotNull(message = "里程不能为空")
    @Min(value = 0, message = "里程不能小于0")
    @Max(value = 500000, message = "里程异常")
    private Integer mileage;

    @NotBlank(message = "变速箱不能为空")
    private String gearbox;

    @NotBlank(message = "燃油类型不能为空")
    private String fuelType;
}
