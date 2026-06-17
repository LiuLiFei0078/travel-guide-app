package com.travel.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("route_detail")
public class RouteDetail {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long routeId;

    private Long spotId;

    private Integer dayNo;

    private Integer sort;

    private String title;

    private String description;

    private String amapPoiId;

    private String longitude;

    private String latitude;

    private String transportMode;

    private String transportDistance;

    private String transportDuration;

    private String transportCost;

    private String transportSummary;

    private String address;

    private String checkinTip;

    private String imageUrl;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
