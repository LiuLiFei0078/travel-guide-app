package com.travel.guide.dto;

import lombok.Data;

@Data
public class UserTravelNoteUpdateRequest {

    private Long userId;

    private Long cityId;

    private String title;

    private String coverImage;

    private String summary;

    private String content;

    private String tags;
}
