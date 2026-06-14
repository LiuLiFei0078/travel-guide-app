package com.travel.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("travel_route")
public class TravelRoute {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long cityId;

    private String title;

    private String coverImage;

    private String summary;

    private Integer days;

    private Integer sort;

    private Integer status;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
