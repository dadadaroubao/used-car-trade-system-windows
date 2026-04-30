package com.usedcar.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("car_image")
public class CarImage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long carId;
    private String imageUrl;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
