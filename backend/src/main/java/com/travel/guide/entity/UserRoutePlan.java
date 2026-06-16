package com.travel.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_route_plan")
public class UserRoutePlan {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String title;

    private String cityName;

    private Integer days;

    private String preferences;

    private String pace;

    private String source;

    private Integer status;

    private String summary;

    private String coverImage;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}