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

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
