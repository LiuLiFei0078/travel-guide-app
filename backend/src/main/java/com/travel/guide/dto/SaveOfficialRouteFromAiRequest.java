package com.travel.guide.dto;

import lombok.Data;

import java.util.List;

@Data
public class SaveOfficialRouteFromAiRequest {

    private Long adminUserId;

    private String title;

    private Long cityId;

    private String cityName;

    private Integer days;

    private String summary;

    private String coverImage;

    private String source;

    private List<OpenPlanStopDTO> allStops;

    private List<OpenPlanTransferDTO> transfers;

    @Data
    public static class OpenPlanStopDTO {
        private Integer dayNo;
        private Integer stopOrder;
        private String amapPoiId;
        private Long spotId;
        private String name;
        private String address;
        private String longitude;
        private String latitude;
        private String imageUrl;
        private String description;
        private String startTime;
        private String endTime;
        private Integer stayMinutes;
        private String checkinTip;
    }

    @Data
    public static class OpenPlanTransferDTO {
        private Integer fromStopOrder;
        private Integer toStopOrder;
        private String fromName;
        private String toName;
        private String recommendedMode;
        private List<String> alternativeModes;
        private String distance;
        private String duration;
        private String cost;
        private String summary;
        private List<String> steps;
    }
}