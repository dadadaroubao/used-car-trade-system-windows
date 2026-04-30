package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("browse_log")
public class BrowseLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long carId;
    private String behaviorType;
    private LocalDateTime createdAt;
}
