package com.travel.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("scenic_spot")
public class ScenicSpot {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long cityId;

    private String name;

    private String coverImage;

    private String address;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String openTime;

    private String ticketPrice;

    private String description;

    private String tips;

    private String amapPoiId;

    private String formattedAddress;

    private Integer sort;

    private Integer status;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
