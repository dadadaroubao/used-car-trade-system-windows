package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("analytics_price_bucket")
public class AnalyticsPriceBucket {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String batchNo;
    private String bucketLabel;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Long vehicleCount;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
