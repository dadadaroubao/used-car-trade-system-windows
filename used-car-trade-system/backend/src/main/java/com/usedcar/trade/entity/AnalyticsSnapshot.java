package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("analytics_snapshot")
public class AnalyticsSnapshot {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String snapshotType;
    private String snapshotKey;
    private String payload;
    private LocalDateTime createdAt;
}
