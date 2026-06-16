package com.travel.guide.dto;

import lombok.Data;

@Data
public class AmapRoutePlanRequest {

    private String originLongitude;

    private String originLatitude;

    private String destinationLongitude;

    private String destinationLatitude;

    private String city;

    private String mode;
}