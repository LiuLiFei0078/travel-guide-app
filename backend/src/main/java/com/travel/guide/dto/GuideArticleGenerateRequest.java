package com.travel.guide.dto;

import lombok.Data;

@Data
public class GuideArticleGenerateRequest {

    private Long cityId;

    private String cityName;

    private String title;

    private String summary;

    private String content;

    private String tags;
}
