package com.travel.guide.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class TripPlanGenerateRequest {

    private Long cityId;

    private String cityName;

    @NotNull(message = "旅行天数不能为空")
    private Integer days;

    private List<String> preferences;

    private String pace;
}
