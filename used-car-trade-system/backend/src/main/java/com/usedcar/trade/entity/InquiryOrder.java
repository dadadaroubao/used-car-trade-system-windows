package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("inquiry_order")
public class InquiryOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long carId;
    private Long buyerId;
    private Long sellerId;
    private String message;
    private InquiryStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
