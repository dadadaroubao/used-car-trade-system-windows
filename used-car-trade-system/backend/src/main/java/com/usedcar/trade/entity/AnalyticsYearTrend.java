package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("analytics_year_trend")
public class AnalyticsYearTrend {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String batchNo;
    private Integer regYear;
    private Long vehicleCount;
    private BigDecimal avgPrice;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
