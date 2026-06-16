package com.travel.guide.vo;

import lombok.Data;

import java.util.List;

@Data
public class UserRoutePlanVO {

    private Long id;

    private Long userId;

    private String title;

    private String cityName;

    private Integer days;

    private String preferences;

    private String pace;

    private String source;

    private Integer status;

    private String summary;

    private String coverImage;

    private String createdTime;

    private String updatedTime;

    private List<UserRoutePlanStopVO> stops;

    private List<UserRoutePlanTransferVO> transfers;

    private List<DailyGroupVO> dailyPlans;

    @Data
    public static class UserRoutePlanStopVO {
        private Long id;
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
    public static class UserRoutePlanTransferVO {
        private Long id;
        private Integer fromStopOrder;
        private Integer toStopOrder;
        private String fromName;
        private String toName;
        private String mode;
        private String distance;
        private String duration;
        private String cost;
        private String summary;
        private List<String> steps;
    }

    @Data
    public static class DailyGroupVO {
        private Integer dayNo;
        private String title;
        private String summary;
        private List<UserRoutePlanStopVO> stops;
    }
}