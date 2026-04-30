package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("trade_record")
public class TradeRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long carId;
    private Long buyerId;
    private Long sellerId;
    private BigDecimal dealPrice;
    private LocalDateTime dealTime;
    private TradeRecordStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
