package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.dto.TripPlanGenerateRequest;
import com.travel.guide.entity.City;
import com.travel.guide.entity.GuideArticle;
import com.travel.guide.entity.ScenicSpot;
import com.travel.guide.entity.TravelRoute;
import com.travel.guide.service.CityService;
import com.travel.guide.service.GuideArticleService;
import com.travel.guide.service.ScenicSpotService;
import com.travel.guide.service.TravelRouteService;
import com.travel.guide.service.TripPlannerService;
import com.travel.guide.vo.TripPlanVO;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TripPlannerServiceImpl implements TripPlannerService {

    private static final int MAX_DAYS = 7;

    private static final String DEFAULT_PACE = "normal";

    private static final String DEFAULT_PREFERENCE = "classic";

    private final CityService cityService;

    private final ScenicSpotService scenicSpotService;

    private final GuideArticleService guideArticleService;

    private final TravelRouteService travelRouteService;

    public TripPlannerServiceImpl(CityService cityService,
                                  ScenicSpotService scenicSpotService,
                                  GuideArticleService guideArticleService,
                                  TravelRouteService travelRouteService) {
        this.cityService = cityService;
        this.scenicSpotService = scenicSpotService;
        this.guideArticleService = guideArticleService;
        this.travelRouteService = travelRouteService;
    }

    @Override
    public TripPlanVO generate(TripPlanGenerateRequest request) {
        validateRequest(request);

        City city = cityService.getById(request.getCityId());
        if (city == null) {
            throw new IllegalArgumentException("城市不存在");
        }

        String pace = normalizePace(request.getPace());
        List<String> preferences = normalizePreferences(request.getPreferences());
        List<ScenicSpot> spots = listCitySpots(city.getId());
        List<GuideArticle> guides = listRecommendGuides(city.getId());
        List<TravelRoute> routes = listRecommendRoutes(city.getId(), request.getDays());

        TripPlanVO plan = new TripPlanVO();
        plan.setCity(buildCity(city));
        plan.setDays(request.getDays());
        plan.setPace(pace);
        plan.setPreferences(preferences);
        plan.setTitle(city.getName() + " " + request.getDays() + " 日智能行程");
        plan.setSummary(buildSummary(city.getName(), request.getDays(), pace, preferences));
        plan.setDailyPlans(buildDailyPlans(request.getDays(), pace, preferences, spots));
        plan.setRecommendGuides(guides);
        plan.setRecommendRoutes(routes);
        plan.setTips(buildTips(preferences, request.getDays(), spots.isEmpty()));
        plan.setGeneratedTime(LocalDateTime.now());
        return plan;
    }

    @Override
    public Map<String, Object> options() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("preferences", preferenceOptions());
        result.put("paces", paceOptions());
        result.put("maxDays", MAX_DAYS);
        return result;
    }

    private void validateRequest(TripPlanGenerateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (request.getCityId() == null) {
            throw new IllegalArgumentException("城市ID不能为空");
        }
        if (request.getDays() == null || request.getDays() < 1) {
            throw new IllegalArgumentException("旅行天数必须大于 0");
        }
        if (request.getDays() > MAX_DAYS) {
            throw new IllegalArgumentException("当前最多支持 7 天游规划");
        }
    }

    private TripPlanVO.SimpleCityVO buildCity(City city) {
        TripPlanVO.SimpleCityVO cityVO = new TripPlanVO.SimpleCityVO();
        cityVO.setId(city.getId());
        cityVO.setName(city.getName());
        return cityVO;
    }

    private List<ScenicSpot> listCitySpots(Long cityId) {
        LambdaQueryWrapper<ScenicSpot> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(ScenicSpot::getCityId, cityId)
                .eq(ScenicSpot::getStatus, 1)
                .orderByAsc(ScenicSpot::getSort)
                .orderByAsc(ScenicSpot::getId);
        return scenicSpotService.list(queryWrapper);
    }

    private List<GuideArticle> listRecommendGuides(Long cityId) {
        LambdaQueryWrapper<GuideArticle> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(GuideArticle::getCityId, cityId)
                .eq(GuideArticle::getStatus, 1)
                .orderByAsc(GuideArticle::getSort)
                .orderByDesc(GuideArticle::getId);
        return guideArticleService.page(new Page<>(1, 3), queryWrapper).getRecords();
    }

    private List<TravelRoute> listRecommendRoutes(Long cityId, Integer days) {
        LambdaQueryWrapper<TravelRoute> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(TravelRoute::getCityId, cityId)
                .eq(TravelRoute::getStatus, 1)
                .orderByAsc(TravelRoute::getSort)
                .orderByDesc(TravelRoute::getId);

        return travelRouteService.list(queryWrapper)
                .stream()
                .sorted(Comparator
                        .comparingInt((TravelRoute route) -> Math.abs((route.getDays() == null ? days : route.getDays()) - days))
                        .thenComparing(route -> route.getSort() == null ? 0 : route.getSort())
                        .thenComparing(TravelRoute::getId, Comparator.reverseOrder()))
                .limit(3)
                .toList();
    }

    private List<TripPlanVO.DailyPlanVO> buildDailyPlans(Integer days,
                                                         String pace,
                                                         List<String> preferences,
                                                         List<ScenicSpot> spots) {
        List<TripPlanVO.DailyPlanVO> dailyPlans = new ArrayList<>();
        int spotsPerDay = spotsPerDay(pace);
        int spotIndex = 0;

        for (int day = 1; day <= days; day++) {
            int remaining = Math.max(spots.size() - spotIndex, 0);
            int count = Math.min(spotsPerDay, remaining);
            List<ScenicSpot> daySpots = count == 0 ? List.of() : spots.subList(spotIndex, spotIndex + count);
            spotIndex += count;

            TripPlanVO.DailyPlanVO dailyPlan = new TripPlanVO.DailyPlanVO();
            dailyPlan.setDayNo(day);
            dailyPlan.setTitle(dayTitle(day));
            dailyPlan.setItems(buildPlanItems(daySpots));
            dailyPlan.setFoodSuggestion(foodSuggestion(preferences));
            dailyPlan.setTransportSuggestion("建议优先使用地铁、公交或打车，合理安排同区域景点");
            dailyPlan.setDaySummary(daySummary(day, daySpots.isEmpty()));
            dailyPlans.add(dailyPlan);
        }

        return dailyPlans;
    }

    private List<TripPlanVO.PlanItemVO> buildPlanItems(List<ScenicSpot> spots) {
        List<TripPlanVO.PlanItemVO> items = new ArrayList<>();
        List<String> timeRanges = timeRanges(spots.size());
        for (int index = 0; index < spots.size(); index++) {
            ScenicSpot spot = spots.get(index);
            TripPlanVO.PlanItemVO item = new TripPlanVO.PlanItemVO();
            item.setTimeRange(timeRanges.get(index));
            item.setSpotId(spot.getId());
            item.setSpotName(spot.getName());
            item.setCoverImage(spot.getCoverImage());
            item.setAddress(spot.getAddress());
            item.setDescription(spot.getDescription());
            item.setTips(spot.getTips());
            items.add(item);
        }
        return items;
    }

    private String buildSummary(String cityName, Integer days, String pace, List<String> preferences) {
        return "根据你的" + paceLabel(pace) + "节奏和" + preferenceLabelText(preferences)
                + "偏好，为你生成了 " + cityName + " " + days + " 日行程建议。";
    }

    private List<String> buildTips(List<String> preferences, Integer days, boolean noSpots) {
        List<String> tips = new ArrayList<>();
        tips.add("出行前请关注天气变化。");
        tips.add("热门景点建议提前预约。");
        tips.add("行程仅为智能推荐，可根据体力灵活调整。");
        if (noSpots) {
            tips.add("当前城市景点数据不足，请先在后台添加景点。");
        } else if (preferences.contains("photo")) {
            tips.add("拍照打卡建议预留清晨或傍晚的柔和光线时段。");
        } else if (preferences.contains("family")) {
            tips.add("亲子出行建议适当增加休息时间和备用路线。");
        } else if (days >= 3) {
            tips.add("多日行程建议把核心景点和休闲探索错开安排。");
        }
        if (preferences.contains("budget") && tips.size() < 5) {
            tips.add("经济出行可优先选择公共交通和景区周边简餐。");
        }
        return tips.stream().limit(5).toList();
    }

    private String normalizePace(String pace) {
        if (!StringUtils.hasText(pace)) {
            return DEFAULT_PACE;
        }
        return paceOptions().stream()
                .map(option -> String.valueOf(option.get("value")))
                .filter(value -> value.equals(pace))
                .findFirst()
                .orElse(DEFAULT_PACE);
    }

    private List<String> normalizePreferences(List<String> preferences) {
        Set<String> allowed = new LinkedHashSet<>();
        preferenceOptions().forEach(option -> allowed.add(String.valueOf(option.get("value"))));

        if (CollectionUtils.isEmpty(preferences)) {
            return List.of(DEFAULT_PREFERENCE);
        }

        List<String> normalized = preferences.stream()
                .filter(StringUtils::hasText)
                .filter(allowed::contains)
                .distinct()
                .toList();
        return normalized.isEmpty() ? List.of(DEFAULT_PREFERENCE) : normalized;
    }

    private int spotsPerDay(String pace) {
        if ("compact".equals(pace)) {
            return 3;
        }
        return 2;
    }

    private String dayTitle(int dayNo) {
        return switch (dayNo) {
            case 1 -> "第 1 天：城市初体验";
            case 2 -> "第 2 天：经典深度游";
            case 3 -> "第 3 天：休闲探索";
            default -> "第 " + dayNo + " 天：自由探索";
        };
    }

    private String daySummary(int dayNo, boolean noSpots) {
        if (noSpots) {
            return "这一天暂未安排景点，可先收藏感兴趣的地点后再调整。";
        }
        return switch (dayNo) {
            case 1 -> "这一天适合熟悉城市核心景点。";
            case 2 -> "这一天适合深入体验城市文化与生活气息。";
            case 3 -> "这一天适合放慢节奏，补充轻松探索。";
            default -> "这一天可以根据体力和兴趣灵活调整。";
        };
    }

    private List<String> timeRanges(int count) {
        return switch (count) {
            case 1 -> List.of("09:30-12:00");
            case 2 -> List.of("09:00-12:00", "14:00-17:00");
            case 3 -> List.of("09:00-11:00", "12:30-14:30", "15:30-17:30");
            default -> List.of();
        };
    }

    private String foodSuggestion(List<String> preferences) {
        if (preferences.contains("food")) {
            return "建议安排本地特色美食和休闲街区。";
        }
        return "建议根据当天景点位置就近用餐。";
    }

    private String paceLabel(String pace) {
        return paceOptions().stream()
                .filter(option -> pace.equals(option.get("value")))
                .map(option -> String.valueOf(option.get("label")))
                .findFirst()
                .orElse("适中");
    }

    private String preferenceLabelText(List<String> preferences) {
        Map<String, String> labels = new LinkedHashMap<>();
        preferenceOptions().forEach(option -> labels.put(String.valueOf(option.get("value")), String.valueOf(option.get("label"))));
        return preferences.stream()
                .map(value -> labels.getOrDefault(value, value))
                .reduce((left, right) -> left + "、" + right)
                .orElse("经典必玩");
    }

    private List<Map<String, String>> preferenceOptions() {
        return List.of(
                option("classic", "经典必玩"),
                option("culture", "历史文化"),
                option("food", "美食休闲"),
                option("family", "亲子友好"),
                option("photo", "拍照打卡"),
                option("nature", "自然风光"),
                option("budget", "经济实惠")
        );
    }

    private List<Map<String, String>> paceOptions() {
        return List.of(
                option("relaxed", "轻松"),
                option("normal", "适中"),
                option("compact", "紧凑")
        );
    }

    private Map<String, String> option(String value, String label) {
        Map<String, String> option = new LinkedHashMap<>();
        option.put("value", value);
        option.put("label", label);
        return option;
    }
}
