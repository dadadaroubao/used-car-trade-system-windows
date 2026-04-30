package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("car")
public class Car {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sellerId;
    private String title;
    private String brand;
    private String model;
    private Integer regYear;
    private Integer mileage;
    private BigDecimal price;
    private String gearbox;
    private String fuelType;
    private String city;
    private String color;
    private String description;
    private String conditionInfo;
    private String contactPhone;
    private CarStatus status;
    private String coverImage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
