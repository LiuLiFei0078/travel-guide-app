package com.travel.guide.dto;

import lombok.Data;

import java.util.List;

@Data
public class OpenTripPlanRequest {

    private Long userId;

    private String cityName;

    private Integer days;

    private List<String> placeKeywords;

    private List<AmapPoiDTO> selectedPois;

    private List<String> preferences;

    private String pace;

    private List<String> preferredTransportModes;

    private String startTime;

    private String extraRequirement;

    @Data
    public static class AmapPoiDTO {
        private String amapPoiId;
        private String name;
        private String address;
        private String longitude;
        private String latitude;
        private String city;
        private String district;
    }
}