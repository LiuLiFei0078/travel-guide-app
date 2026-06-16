package com.travel.guide.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserTravelNoteVO {

    private Long id;

    private Long userId;

    private String username;

    private String nickname;

    private String avatar;

    private Long cityId;

    private String cityName;

    private String title;

    private String coverImage;

    private String summary;

    private String content;

    private String tags;

    private Integer status;

    private String statusText;

    private String rejectReason;

    private Integer viewCount;

    private Integer sort;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
