package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("price_prediction")
public class PricePrediction {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long carId;
    private String brand;
    private String model;
    private Integer regYear;
    private Integer mileage;
    private BigDecimal predictedPrice;
    private BigDecimal confidenceScore;
    private String source;
    private LocalDateTime createdAt;
}
