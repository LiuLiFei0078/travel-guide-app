package com.travel.guide.vo;

import com.travel.guide.entity.GuideArticle;
import com.travel.guide.entity.TravelRoute;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class TripPlanVO {

    private SimpleCityVO city;

    private Integer days;

    private String pace;

    private List<String> preferences;

    private String title;

    private String summary;

    private List<DailyPlanVO> dailyPlans;

    private List<GuideArticle> recommendGuides;

    private List<TravelRoute> recommendRoutes;

    private List<String> tips;

    private LocalDateTime generatedTime;

    @Data
    public static class SimpleCityVO {

        private Long id;

        private String name;
    }

    @Data
    public static class DailyPlanVO {

        private Integer dayNo;

        private String title;

        private List<PlanItemVO> items;

        private String foodSuggestion;

        private String transportSuggestion;

        private String daySummary;
    }

    @Data
    public static class PlanItemVO {

        private String timeRange;

        private Long spotId;

        private String spotName;

        private String coverImage;

        private String address;

        private String description;

        private String tips;

        private String longitude;

        private String latitude;

        private String amapPoiId;
    }
}
