package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.guide.config.AiProperties;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TripPlannerServiceImpl implements TripPlannerService {

    private static final Logger log = LoggerFactory.getLogger(TripPlannerServiceImpl.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final int MAX_DAYS = 7;

    private static final String DEFAULT_PACE = "normal";

    private static final String DEFAULT_PREFERENCE = "classic";

    private final CityService cityService;

    private final ScenicSpotService scenicSpotService;

    private final GuideArticleService guideArticleService;

    private final TravelRouteService travelRouteService;

    private final AiProperties aiProperties;

    public TripPlannerServiceImpl(CityService cityService,
                                  ScenicSpotService scenicSpotService,
                                  GuideArticleService guideArticleService,
                                  TravelRouteService travelRouteService,
                                  AiProperties aiProperties) {
        this.cityService = cityService;
        this.scenicSpotService = scenicSpotService;
        this.guideArticleService = guideArticleService;
        this.travelRouteService = travelRouteService;
        this.aiProperties = aiProperties;
    }

    @Override
    public TripPlanVO generate(TripPlanGenerateRequest request) {
        validateRequest(request);
        City city = resolveCity(request);
        request.setCityId(city.getId());
        request.setCityName(city.getName());
        log.info("开始生成智能行程：cityId={}, cityName={}, days={}, pace={}",
                city.getId(), city.getName(), request.getDays(), normalizePace(request.getPace()));

        String pace = normalizePace(request.getPace());
        List<String> preferences = normalizePreferences(request.getPreferences());
        List<ScenicSpot> spots = listCitySpots(city.getId());
        List<GuideArticle> guides = listRecommendGuides(city.getId());
        List<TravelRoute> routes = listRecommendRoutes(city.getId(), request.getDays());

        if (shouldUseAi()) {
            log.info("AI 规划已启用，provider={}, model={}", aiProvider(), aiModel());
            try {
                TripPlanVO aiPlan = generateByAi(request, city, pace, preferences, spots, guides, routes);
                log.info("DeepSeek 行程规划成功");
                return aiPlan;
            } catch (Exception ex) {
                log.warn("DeepSeek 行程规划失败，已回退规则版：原因={}", sanitizeExceptionMessage(ex));
            }
        } else if (Boolean.TRUE.equals(aiProperties.getEnabled())) {
            log.info("未配置 AI Key，使用规则版行程规划");
        } else {
            log.info("AI 未启用，使用规则版行程规划");
        }

        return generateByRule(request, city, pace, preferences, spots, guides, routes);
    }

    @Override
    public Map<String, Object> options() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("preferences", preferenceOptions());
        result.put("paces", paceOptions());
        result.put("maxDays", MAX_DAYS);
        return result;
    }

    private TripPlanVO generateByRule(TripPlanGenerateRequest request,
                                      City city,
                                      String pace,
                                      List<String> preferences,
                                      List<ScenicSpot> spots,
                                      List<GuideArticle> guides,
                                      List<TravelRoute> routes) {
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
        log.info("规则版行程规划生成成功：cityId={}, days={}", city.getId(), request.getDays());
        return plan;
    }

    private TripPlanVO generateByAi(TripPlanGenerateRequest request,
                                    City city,
                                    String pace,
                                    List<String> preferences,
                                    List<ScenicSpot> spots,
                                    List<GuideArticle> guides,
                                    List<TravelRoute> routes) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", aiModel());
        payload.put("messages", List.of(
                Map.of(
                        "role", "system",
                        "content", "你是专业中文旅行规划师。请严格基于用户提供的本地数据生成行程，只输出 JSON 对象，不要输出 Markdown。"
                ),
                Map.of(
                        "role", "user",
                        "content", buildAiPrompt(request, city, pace, preferences, spots, guides, routes)
                )
        ));
        payload.put("temperature", 0.7);
        payload.put("stream", false);
        payload.put("response_format", Map.of("type", "json_object"));

        String requestBody = OBJECT_MAPPER.writeValueAsString(payload);
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(chatCompletionsUrl()))
                .timeout(Duration.ofSeconds(aiTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + aiProperties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(aiTimeoutSeconds()))
                .build();
        HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("DeepSeek HTTP status " + response.statusCode());
        }

        JsonNode root = OBJECT_MAPPER.readTree(response.body());
        String content = root.path("choices").path(0).path("message").path("content").asText();
        if (!StringUtils.hasText(content)) {
            throw new IllegalStateException("DeepSeek response content is empty");
        }

        JsonNode planNode = OBJECT_MAPPER.readTree(extractJsonObject(content));
        TripPlanVO plan = buildPlanFromAiContent(planNode, request, city, pace, preferences, spots, guides, routes);
        if (CollectionUtils.isEmpty(plan.getDailyPlans())) {
            throw new IllegalStateException("DeepSeek response dailyPlans is empty");
        }
        boolean hasAnyItem = plan.getDailyPlans().stream()
                .anyMatch(day -> !CollectionUtils.isEmpty(day.getItems()));
        if (!spots.isEmpty() && !hasAnyItem) {
            throw new IllegalStateException("DeepSeek response has no valid spot items");
        }
        return plan;
    }

    private TripPlanVO buildPlanFromAiContent(JsonNode planNode,
                                              TripPlanGenerateRequest request,
                                              City city,
                                              String pace,
                                              List<String> preferences,
                                              List<ScenicSpot> spots,
                                              List<GuideArticle> guides,
                                              List<TravelRoute> routes) {
        TripPlanVO plan = new TripPlanVO();
        plan.setCity(buildCity(city));
        plan.setDays(request.getDays());
        plan.setPace(pace);
        plan.setPreferences(preferences);
        plan.setTitle(textValue(planNode, "title", city.getName() + " " + request.getDays() + " 日智能行程"));
        plan.setSummary(textValue(planNode, "summary", buildSummary(city.getName(), request.getDays(), pace, preferences)));
        plan.setDailyPlans(parseAiDailyPlans(planNode.path("dailyPlans"), request.getDays(), pace, preferences, spots));
        plan.setRecommendGuides(guides);
        plan.setRecommendRoutes(routes);
        plan.setTips(parseStringList(planNode.path("tips"), buildTips(preferences, request.getDays(), spots.isEmpty())));
        plan.setGeneratedTime(LocalDateTime.now());
        return plan;
    }

    private List<TripPlanVO.DailyPlanVO> parseAiDailyPlans(JsonNode dailyPlansNode,
                                                           Integer days,
                                                           String pace,
                                                           List<String> preferences,
                                                           List<ScenicSpot> spots) {
        List<TripPlanVO.DailyPlanVO> rulePlans = buildDailyPlans(days, pace, preferences, spots);
        Map<Integer, TripPlanVO.DailyPlanVO> rulePlanMap = rulePlans.stream()
                .collect(Collectors.toMap(TripPlanVO.DailyPlanVO::getDayNo, Function.identity()));
        Map<Long, ScenicSpot> spotMap = spots.stream()
                .collect(Collectors.toMap(ScenicSpot::getId, Function.identity(), (left, right) -> left, LinkedHashMap::new));

        Map<Integer, JsonNode> aiDayMap = new LinkedHashMap<>();
        if (dailyPlansNode.isArray()) {
            for (int index = 0; index < dailyPlansNode.size(); index++) {
                JsonNode dayNode = dailyPlansNode.get(index);
                int dayNo = dayNode.path("dayNo").asInt(index + 1);
                if (dayNo >= 1 && dayNo <= days) {
                    aiDayMap.put(dayNo, dayNode);
                }
            }
        }

        List<TripPlanVO.DailyPlanVO> result = new ArrayList<>();
        for (int dayNo = 1; dayNo <= days; dayNo++) {
            TripPlanVO.DailyPlanVO rulePlan = rulePlanMap.get(dayNo);
            JsonNode dayNode = aiDayMap.get(dayNo);
            if (dayNode == null) {
                result.add(rulePlan);
                continue;
            }

            TripPlanVO.DailyPlanVO dailyPlan = new TripPlanVO.DailyPlanVO();
            dailyPlan.setDayNo(dayNo);
            dailyPlan.setTitle(textValue(dayNode, "title", rulePlan.getTitle()));
            dailyPlan.setItems(parseAiPlanItems(dayNode.path("items"), spotMap, rulePlan.getItems()));
            dailyPlan.setFoodSuggestion(textValue(dayNode, "foodSuggestion", rulePlan.getFoodSuggestion()));
            dailyPlan.setTransportSuggestion(textValue(dayNode, "transportSuggestion", rulePlan.getTransportSuggestion()));
            dailyPlan.setDaySummary(textValue(dayNode, "daySummary", rulePlan.getDaySummary()));
            result.add(dailyPlan);
        }
        return result;
    }

    private List<TripPlanVO.PlanItemVO> parseAiPlanItems(JsonNode itemsNode,
                                                         Map<Long, ScenicSpot> spotMap,
                                                         List<TripPlanVO.PlanItemVO> fallbackItems) {
        List<TripPlanVO.PlanItemVO> result = new ArrayList<>();
        if (itemsNode.isArray()) {
            for (JsonNode itemNode : itemsNode) {
                Long spotId = longValue(itemNode, "spotId");
                ScenicSpot spot = spotId == null ? null : spotMap.get(spotId);
                if (spot == null) {
                    continue;
                }
                TripPlanVO.PlanItemVO item = buildPlanItem(spot, textValue(itemNode, "timeRange", "自由安排"));
                result.add(item);
            }
        }
        return result.isEmpty() ? fallbackItems : result;
    }

    private String buildAiPrompt(TripPlanGenerateRequest request,
                                 City city,
                                 String pace,
                                 List<String> preferences,
                                 List<ScenicSpot> spots,
                                 List<GuideArticle> guides,
                                 List<TravelRoute> routes) throws Exception {
        return """
                请为用户生成中文旅行行程。必须只使用下面提供的本地数据，景点必须使用提供的 spotId。

                用户需求：
                - 城市：%s，cityId=%d
                - 天数：%d
                - 节奏：%s
                - 偏好：%s

                可用景点（最多 12 个）：
                %s

                可参考攻略（最多 5 篇）：
                %s

                可参考路线（最多 5 条）：
                %s

                只返回以下 JSON 结构，不要添加解释、Markdown 或代码块：
                {
                  "title": "行程标题",
                  "summary": "100字以内行程概述",
                  "dailyPlans": [
                    {
                      "dayNo": 1,
                      "title": "第1天标题",
                      "daySummary": "当天概述",
                      "foodSuggestion": "餐饮建议",
                      "transportSuggestion": "交通建议",
                      "items": [
                        {
                          "timeRange": "09:00-12:00",
                          "spotId": 1,
                          "spotName": "景点名"
                        }
                      ]
                    }
                  ],
                  "tips": ["出行提示1", "出行提示2"]
                }
                """.formatted(
                city.getName(),
                city.getId(),
                request.getDays(),
                pace,
                preferences,
                OBJECT_MAPPER.writeValueAsString(spots.stream().limit(12).map(this::spotPayload).toList()),
                OBJECT_MAPPER.writeValueAsString(guides.stream().limit(5).map(this::guidePayload).toList()),
                OBJECT_MAPPER.writeValueAsString(routes.stream().limit(5).map(this::routePayload).toList())
        );
    }

    private Map<String, Object> spotPayload(ScenicSpot spot) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", spot.getId());
        item.put("name", spot.getName());
        item.put("address", spot.getAddress());
        item.put("openTime", spot.getOpenTime());
        item.put("ticketPrice", spot.getTicketPrice());
        item.put("description", spot.getDescription());
        item.put("tips", spot.getTips());
        return item;
    }

    private Map<String, Object> guidePayload(GuideArticle guide) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", guide.getId());
        item.put("title", guide.getTitle());
        item.put("summary", guide.getSummary());
        item.put("tags", guide.getTags());
        return item;
    }

    private Map<String, Object> routePayload(TravelRoute route) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", route.getId());
        item.put("title", route.getTitle());
        item.put("summary", route.getSummary());
        item.put("days", route.getDays());
        return item;
    }

    private void validateRequest(TripPlanGenerateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (request.getCityId() == null && !StringUtils.hasText(request.getCityName())) {
            throw new IllegalArgumentException("城市不能为空");
        }
        if (request.getDays() == null || request.getDays() < 1) {
            throw new IllegalArgumentException("旅行天数必须大于 0");
        }
        if (request.getDays() > MAX_DAYS) {
            throw new IllegalArgumentException("当前最多支持 7 天游玩规划");
        }
    }

    private City resolveCity(TripPlanGenerateRequest request) {
        if (request.getCityId() != null) {
            City city = cityService.getById(request.getCityId());
            if (city == null) {
                throw new IllegalArgumentException("城市不存在");
            }
            return city;
        }

        String cityName = request.getCityName().trim();
        LambdaQueryWrapper<City> exactWrapper = new LambdaQueryWrapper<>();
        exactWrapper.eq(City::getName, cityName).last("LIMIT 1");
        City city = cityService.getOne(exactWrapper, false);
        if (city != null) {
            return city;
        }

        LambdaQueryWrapper<City> prefixWrapper = new LambdaQueryWrapper<>();
        prefixWrapper.likeRight(City::getName, cityName).last("LIMIT 1");
        city = cityService.getOne(prefixWrapper, false);
        if (city == null) {
            throw new IllegalArgumentException("未找到该城市，请先在后台城市管理中添加该城市");
        }
        return city;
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
            items.add(buildPlanItem(spots.get(index), timeRanges.get(index)));
        }
        return items;
    }

    private TripPlanVO.PlanItemVO buildPlanItem(ScenicSpot spot, String timeRange) {
        TripPlanVO.PlanItemVO item = new TripPlanVO.PlanItemVO();
        item.setTimeRange(timeRange);
        item.setSpotId(spot.getId());
        item.setSpotName(spot.getName());
        item.setCoverImage(spot.getCoverImage());
        item.setAddress(spot.getAddress());
        item.setDescription(spot.getDescription());
        item.setTips(spot.getTips());
        if (spot.getLongitude() != null) {
            item.setLongitude(String.valueOf(spot.getLongitude()));
        }
        if (spot.getLatitude() != null) {
            item.setLatitude(String.valueOf(spot.getLatitude()));
        }
        item.setAmapPoiId(spot.getAmapPoiId());
        return item;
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

    private boolean shouldUseAi() {
        return Boolean.TRUE.equals(aiProperties.getEnabled()) && StringUtils.hasText(aiProperties.getApiKey());
    }

    private String aiProvider() {
        return StringUtils.hasText(aiProperties.getProvider()) ? aiProperties.getProvider().trim() : "deepseek";
    }

    private String aiModel() {
        return StringUtils.hasText(aiProperties.getModel()) ? aiProperties.getModel().trim() : "deepseek-v4-flash";
    }

    private int aiTimeoutSeconds() {
        int timeoutSeconds = aiProperties.getTimeoutSeconds() == null ? 30 : aiProperties.getTimeoutSeconds();
        return Math.max(3, Math.min(timeoutSeconds, 120));
    }

    private String chatCompletionsUrl() {
        String baseUrl = StringUtils.hasText(aiProperties.getBaseUrl())
                ? aiProperties.getBaseUrl().trim()
                : "https://api.deepseek.com";
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        if (baseUrl.endsWith("/chat/completions")) {
            return baseUrl;
        }
        return baseUrl + "/chat/completions";
    }

    private String extractJsonObject(String content) {
        String text = content.trim();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```(?:json)?\\s*", "");
            text = text.replaceFirst("\\s*```$", "");
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("DeepSeek response is not a JSON object");
        }
        return text.substring(start, end + 1);
    }

    private String textValue(JsonNode node, String field, String fallback) {
        if (node == null || !node.has(field)) {
            return fallback;
        }
        String value = node.path(field).asText();
        return StringUtils.hasText(value) ? value : fallback;
    }

    private Long longValue(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.path(field).isNull()) {
            return null;
        }
        if (node.path(field).canConvertToLong()) {
            return node.path(field).asLong();
        }
        String value = node.path(field).asText();
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private List<String> parseStringList(JsonNode node, List<String> fallback) {
        if (!node.isArray()) {
            return fallback;
        }
        List<String> result = new ArrayList<>();
        for (JsonNode item : node) {
            String value = item.asText();
            if (StringUtils.hasText(value)) {
                result.add(value);
            }
        }
        return result.isEmpty() ? fallback : result.stream().limit(5).toList();
    }

    private String sanitizeExceptionMessage(Exception ex) {
        String message = ex.getMessage();
        if (!StringUtils.hasText(message)) {
            return ex.getClass().getSimpleName();
        }
        return message.length() > 180 ? message.substring(0, 180) + "..." : message;
    }
}
