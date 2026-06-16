package com.travel.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_route_plan_transfer")
public class UserRoutePlanTransfer {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long planId;

    private Long fromStopId;

    private Long toStopId;

    private Integer fromStopOrder;

    private Integer toStopOrder;

    private String fromName;

    private String toName;

    private String mode;

    private String distance;

    private String duration;

    private String cost;

    private String summary;

    private String stepsJson;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}