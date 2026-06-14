package com.travel.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("city")
public class City {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String coverImage;

    private String description;

    private Integer sort;

    private Integer status;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
