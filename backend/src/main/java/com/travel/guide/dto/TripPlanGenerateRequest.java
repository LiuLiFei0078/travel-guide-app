package com.travel.guide.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class TripPlanGenerateRequest {

    @NotNull(message = "城市ID不能为空")
    private Long cityId;

    @NotNull(message = "旅行天数不能为空")
    private Integer days;

    private List<String> preferences;

    private String pace;
}
