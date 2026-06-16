package com.travel.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_travel_note")
public class UserTravelNote {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long cityId;

    private String title;

    private String coverImage;

    private String summary;

    private String content;

    private String tags;

    private Integer status;

    private String rejectReason;

    private Integer viewCount;

    private Integer sort;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
