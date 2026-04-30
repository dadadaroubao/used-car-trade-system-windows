package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("analytics_mileage_scatter")
public class AnalyticsMileageScatter {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String batchNo;
    private String title;
    private String brand;
    private Integer mileage;
    private BigDecimal price;
    private Integer fuelType;
    private String city;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
