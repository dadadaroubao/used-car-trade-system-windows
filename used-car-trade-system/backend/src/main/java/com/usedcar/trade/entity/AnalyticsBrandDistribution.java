package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("analytics_brand_distribution")
public class AnalyticsBrandDistribution {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String batchNo;
    private String brand;
    private Long vehicleCount;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
