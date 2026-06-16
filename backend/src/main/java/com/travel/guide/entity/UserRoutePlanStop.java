package com.travel.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_route_plan_stop")
public class UserRoutePlanStop {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long planId;

    private Integer dayNo;

    private Integer stopOrder;

    private String amapPoiId;

    private Long spotId;

    private String name;

    private String address;

    private String longitude;

    private String latitude;

    private String imageUrl;

    private String description;

    private String startTime;

    private String endTime;

    private Integer stayMinutes;

    private String checkinTip;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}