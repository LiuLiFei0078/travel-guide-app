package com.travel.guide.vo;

import lombok.Data;

import java.util.List;

@Data
public class AmapRouteVO {

    private String mode;

    private String distance;

    private String duration;

    private String cost;

    private String summary;

    private List<String> steps;
}