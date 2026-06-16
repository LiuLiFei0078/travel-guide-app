package com.travel.guide.vo;

import lombok.Data;

import java.util.List;

@Data
public class OpenTripPlanVO {

    private String title;

    private String cityName;

    private Integer days;

    private String summary;

    private List<OpenDailyPlanVO> dailyPlans;

    private List<OpenPlanStopVO> allStops;

    private List<OpenPlanTransferVO> transfers;

    private Boolean canSave;

    private String generatedTime;

    private String source;

    @Data
    public static class OpenDailyPlanVO {
        private Integer dayNo;
        private String title;
        private String summary;
        private List<OpenPlanStopVO> stops;
    }

    @Data
    public static class OpenPlanStopVO {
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
    public static class OpenPlanTransferVO {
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