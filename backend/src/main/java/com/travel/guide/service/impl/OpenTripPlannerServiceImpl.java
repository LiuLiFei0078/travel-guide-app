package com.travel.guide.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.guide.config.AiProperties;
import com.travel.guide.config.AmapProperties;
import com.travel.guide.dto.AmapRoutePlanRequest;
import com.travel.guide.dto.OpenTripPlanRequest;
import com.travel.guide.service.AmapService;
import com.travel.guide.service.OpenTripPlannerService;
import com.travel.guide.vo.AmapPoiVO;
import com.travel.guide.vo.AmapRouteVO;
import com.travel.guide.vo.OpenTripPlanVO;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class OpenTripPlannerServiceImpl implements OpenTripPlannerService {

    private static final Logger log = LoggerFactory.getLogger(OpenTripPlannerServiceImpl.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final int MIN_DAYS = 1;
    private static final int MAX_DAYS = 10;
    private static final String DEFAULT_PACE = "normal";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private static final List<String> DEFAULT_TRANSPORT_MODES = List.of("driving", "transit", "walking", "bicycling");

    private static final Pattern KEYWORD_SPLITTER = Pattern.compile("[\\s,，、;；\n/|]+");

    private static final Set<String> INVALID_CITY_NAMES = Set.of(
            "测试", "测试城市", "全部", "全国", "不限", "不限城市", "请选择城市", "请选择");

    private final AmapService amapService;
    private final AmapProperties amapProperties;
    private final AiProperties aiProperties;
    private final HttpClient httpClient;

    public OpenTripPlannerServiceImpl(AmapService amapService,
                                       AmapProperties amapProperties,
                                       AiProperties aiProperties) {
        this.amapService = amapService;
        this.amapProperties = amapProperties;
        this.aiProperties = aiProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Override
    public OpenTripPlanVO generate(OpenTripPlanRequest request) {
        validateRequest(request);
        log.info("开放式 AI 路线规划：cityName={}, days={}", request.getCityName(), request.getDays());

        OpenTripPlanVO plan = new OpenTripPlanVO();
        plan.setCityName(request.getCityName());
        plan.setDays(request.getDays());
        plan.setGeneratedTime(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        plan.setCanSave(true);

        List<OpenTripPlanRequest.AmapPoiDTO> pois = collectPois(request);
        if (CollectionUtils.isEmpty(pois)) {
            log.warn("开放式 AI 路线规划未找到任何 POI：cityName={}", request.getCityName());
            plan.setTitle(request.getCityName() + " 路线规划");
            plan.setSummary("未找到可用的地点，请检查高德 Key 或调整输入地点。");
            plan.setSource("rule-fallback");
            plan.setDailyPlans(List.of());
            plan.setAllStops(List.of());
            plan.setTransfers(List.of());
            return plan;
        }

        plan.setTitle(buildTitle(request.getCityName(), request.getDays()));
        plan.setSummary(buildSummary(request));

        List<OpenTripPlanVO.OpenPlanTransferVO> transfers = buildTransfers(pois, request);

        if (shouldUseAi()) {
            try {
                List<OpenTripPlanVO.OpenDailyPlanVO> dailyPlans = generateByAi(request, pois, transfers);
                plan.setDailyPlans(dailyPlans);
                plan.setAllStops(extractAllStops(dailyPlans));
                plan.setTransfers(transfers);
                plan.setSource("deepseek");
                log.info("DeepSeek 开放式路线规划成功：cityName={}, days={}", request.getCityName(), request.getDays());
                return plan;
            } catch (Exception ex) {
                log.warn("DeepSeek 开放式路线规划失败，使用规则兜底：原因={}", sanitizeMessage(ex));
            }
        }

        List<OpenTripPlanVO.OpenDailyPlanVO> dailyPlans = generateByRule(request, pois);
        plan.setDailyPlans(dailyPlans);
        plan.setAllStops(extractAllStops(dailyPlans));
        plan.setTransfers(transfers);
        plan.setSource("rule-fallback");
        log.info("规则版开放式路线规划生成成功：cityName={}, days={}, stops={}",
                request.getCityName(), request.getDays(), pois.size());
        return plan;
    }

    private void validateRequest(OpenTripPlanRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (!StringUtils.hasText(request.getCityName())) {
            throw new IllegalArgumentException("城市名称不能为空");
        }
        if (request.getDays() == null || request.getDays() < MIN_DAYS) {
            throw new IllegalArgumentException("旅行天数必须大于 0");
        }
        if (request.getDays() > MAX_DAYS) {
            throw new IllegalArgumentException("当前最多支持 10 天游玩规划");
        }
    }

    private List<OpenTripPlanRequest.AmapPoiDTO> collectPois(OpenTripPlanRequest request) {
        List<OpenTripPlanRequest.AmapPoiDTO> result = new ArrayList<>();
        List<String> failedKeywords = new ArrayList<>();
        if (!CollectionUtils.isEmpty(request.getSelectedPois())) {
            for (OpenTripPlanRequest.AmapPoiDTO dto : request.getSelectedPois()) {
                if (dto == null || !StringUtils.hasText(dto.getName())) {
                    continue;
                }
                result.add(dto);
            }
        }

        if (!CollectionUtils.isEmpty(request.getPlaceKeywords()) && isAmapEnabled()) {
            List<String> keywords = splitKeywords(request.getPlaceKeywords());
            String cityName = cleanCityName(request.getCityName());
            log.info("拆分后的关键词数量：{}, cityName={}", keywords.size(), cityName);

            for (String keyword : keywords) {
                boolean already = result.stream()
                        .anyMatch(p -> p.getName() != null && p.getName().contains(keyword));
                if (already) {
                    continue;
                }
                try {
                    List<AmapPoiVO> searchResult = amapService.searchPois(keyword, cityName);
                    if (!CollectionUtils.isEmpty(searchResult)) {
                        AmapPoiVO first = searchResult.get(0);
                        result.add(toPoiDto(first));
                    }
                } catch (Exception ex) {
                    String errMsg = sanitizeMessage(ex);
                    log.warn("高德 POI 搜索失败：keyword={}, 原因={}", keyword, errMsg);
                    failedKeywords.add(keyword);
                    if (errMsg.contains("CUQPS_HAS_EXCEEDED_THE_LIMIT") || errMsg.contains("请求过快")) {
                        throw new IllegalStateException("高德搜索过快被限流，请减少地点数量或稍后重试");
                    }
                }
            }
        } else if (!CollectionUtils.isEmpty(request.getPlaceKeywords()) && !isAmapEnabled()) {
            log.info("未配置高德 Web 服务 Key，跳过地点关键词搜索");
        }

        return result;
    }

    private List<String> splitKeywords(List<String> placeKeywords) {
        Set<String> result = new LinkedHashSet<>();
        int maxKeywords = 20;
        for (String keyword : placeKeywords) {
            if (!StringUtils.hasText(keyword)) {
                continue;
            }
            String trimmed = keyword.trim();
            String[] parts = KEYWORD_SPLITTER.split(trimmed);
            for (String part : parts) {
                String cleaned = part.trim();
                if (StringUtils.hasText(cleaned)) {
                    result.add(cleaned);
                    if (result.size() >= maxKeywords) {
                        return new ArrayList<>(result);
                    }
                }
            }
        }
        return new ArrayList<>(result);
    }

    private String cleanCityName(String cityName) {
        if (!StringUtils.hasText(cityName)) {
            return "";
        }
        // 去掉括号中的 ID 信息：如 "常德（ID 5）" -> "常德"
        String cleaned = cityName.replaceAll("[（(][Ii][Dd]\\s*=\\s*\\d+[）)]", "")
                .replaceAll("[（(][Ii][Dd]\\s+\\d+[）)]", "")
                .trim();
        if (!StringUtils.hasText(cleaned)) {
            return "";
        }
        // 如果是无效城市名，返回空字符串
        if (INVALID_CITY_NAMES.contains(cleaned)) {
            return "";
        }
        return cleaned;
    }

    private OpenTripPlanRequest.AmapPoiDTO toPoiDto(AmapPoiVO poi) {
        OpenTripPlanRequest.AmapPoiDTO dto = new OpenTripPlanRequest.AmapPoiDTO();
        dto.setAmapPoiId(poi.getAmapPoiId());
        dto.setName(poi.getName());
        dto.setAddress(poi.getAddress());
        dto.setLongitude(poi.getLongitude());
        dto.setLatitude(poi.getLatitude());
        dto.setCity(poi.getCity());
        dto.setDistrict(poi.getDistrict());
        return dto;
    }

    private boolean isAmapEnabled() {
        return Boolean.TRUE.equals(amapProperties.getEnabled()) && StringUtils.hasText(amapProperties.getWebServiceKey());
    }

    private boolean shouldUseAi() {
        return Boolean.TRUE.equals(aiProperties.getEnabled()) && StringUtils.hasText(aiProperties.getApiKey());
    }

    private String buildTitle(String cityName, Integer days) {
        return cityName + " " + days + " 日开放式智能行程";
    }

    private String buildSummary(OpenTripPlanRequest request) {
        String pace = StringUtils.hasText(request.getPace()) ? request.getPace() : DEFAULT_PACE;
        StringBuilder sb = new StringBuilder("根据您指定的多个地点");
        if (!CollectionUtils.isEmpty(request.getPlaceKeywords())) {
            sb.append("（").append(String.join("、", request.getPlaceKeywords())).append("）");
        }
        sb.append("，为您生成 ").append(request.getCityName()).append(" ").append(request.getDays()).append(" 日路线建议");
        if (StringUtils.hasText(request.getExtraRequirement())) {
            sb.append("，特别考虑：").append(request.getExtraRequirement());
        }
        sb.append("。");
        return sb.toString();
    }

    private List<OpenTripPlanVO.OpenDailyPlanVO> generateByRule(OpenTripPlanRequest request,
                                                                  List<OpenTripPlanRequest.AmapPoiDTO> pois) {
        int days = request.getDays();
        List<OpenTripPlanVO.OpenDailyPlanVO> dailyPlans = new ArrayList<>();

        int total = pois.size();
        int baseCount = total / days;
        int remainder = total % days;
        int index = 0;

        for (int day = 1; day <= days; day++) {
            int dayCount = baseCount + (day <= remainder ? 1 : 0);
            if (dayCount == 0 && day == days) {
                dayCount = Math.max(0, total - index);
            }

            List<OpenTripPlanRequest.AmapPoiDTO> dayPois = new ArrayList<>();
            for (int i = 0; i < dayCount && index < total; i++) {
                dayPois.add(pois.get(index++));
            }

            OpenTripPlanVO.OpenDailyPlanVO dailyPlan = new OpenTripPlanVO.OpenDailyPlanVO();
            dailyPlan.setDayNo(day);
            dailyPlan.setTitle("第 " + day + " 天");
            dailyPlan.setSummary(buildDaySummary(day, dayPois.size()));
            dailyPlan.setStops(buildDayStops(day, dayPois, request.getStartTime()));
            dailyPlans.add(dailyPlan);
        }

        return dailyPlans;
    }

    private String buildDaySummary(int dayNo, int stopCount) {
        if (stopCount == 0) {
            return "当天可自由安排或休息。";
        }
        return "第 " + dayNo + " 天安排 " + stopCount + " 个地点，建议合理安排时间。";
    }

    private List<OpenTripPlanVO.OpenPlanStopVO> buildDayStops(int dayNo,
                                                                List<OpenTripPlanRequest.AmapPoiDTO> pois,
                                                                String startTime) {
        List<OpenTripPlanVO.OpenPlanStopVO> stops = new ArrayList<>();
        String baseTime = StringUtils.hasText(startTime) ? startTime : "09:00";
        int[] hourMinute = parseTime(baseTime);
        int currentHour = hourMinute[0];
        int currentMinute = hourMinute[1];

        for (int i = 0; i < pois.size(); i++) {
            OpenTripPlanRequest.AmapPoiDTO poi = pois.get(i);

            OpenTripPlanVO.OpenPlanStopVO stop = new OpenTripPlanVO.OpenPlanStopVO();
            stop.setDayNo(dayNo);
            stop.setStopOrder(i + 1);
            stop.setAmapPoiId(poi.getAmapPoiId());
            stop.setName(poi.getName());
            stop.setAddress(poi.getAddress());
            stop.setLongitude(poi.getLongitude());
            stop.setLatitude(poi.getLatitude());
            stop.setDescription("基于您指定的地点生成的访问点");
            stop.setCheckinTip("建议提前查询开放时间和门票");

            int stayMinutes = 90 + (i % 3) * 30;
            stop.setStayMinutes(stayMinutes);
            stop.setStartTime(formatTime(currentHour, currentMinute));
            int totalMinutes = currentHour * 60 + currentMinute + stayMinutes;
            stop.setEndTime(formatTime(totalMinutes / 60, totalMinutes % 60));

            currentHour = totalMinutes / 60;
            currentMinute = totalMinutes % 60;
            if (i < pois.size() - 1) {
                totalMinutes += 30;
                currentHour = totalMinutes / 60;
                currentMinute = totalMinutes % 60;
            }

            stops.add(stop);
        }

        return stops;
    }

    private int[] parseTime(String time) {
        try {
            String[] parts = time.split(":");
            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
        } catch (Exception ex) {
            return new int[]{9, 0};
        }
    }

    private String formatTime(int hour, int minute) {
        int h = ((hour % 24) + 24) % 24;
        int m = ((minute % 60) + 60) % 60;
        return String.format("%02d:%02d", h, m);
    }

    private List<OpenTripPlanVO.OpenPlanTransferVO> buildTransfers(List<OpenTripPlanRequest.AmapPoiDTO> pois,
                                                                     OpenTripPlanRequest request) {
        List<OpenTripPlanVO.OpenPlanTransferVO> transfers = new ArrayList<>();
        if (pois.size() < 2) {
            return transfers;
        }

        String preferredMode = pickPreferredMode(request.getPreferredTransportModes());
        for (int i = 0; i < pois.size() - 1; i++) {
            OpenTripPlanRequest.AmapPoiDTO from = pois.get(i);
            OpenTripPlanRequest.AmapPoiDTO to = pois.get(i + 1);

            OpenTripPlanVO.OpenPlanTransferVO transfer = new OpenTripPlanVO.OpenPlanTransferVO();
            transfer.setFromStopOrder(i + 1);
            transfer.setToStopOrder(i + 2);
            transfer.setFromName(from.getName());
            transfer.setToName(to.getName());
            transfer.setRecommendedMode(preferredMode);
            transfer.setAlternativeModes(DEFAULT_TRANSPORT_MODES);
            transfer.setSummary("从 " + from.getName() + " 前往 " + to.getName());

            tryPlanRoute(transfer, from, to, preferredMode);
            transfers.add(transfer);
        }
        return transfers;
    }

    private String pickPreferredMode(List<String> preferredTransportModes) {
        if (CollectionUtils.isEmpty(preferredTransportModes)) {
            return "transit";
        }
        for (String mode : preferredTransportModes) {
            if (StringUtils.hasText(mode) && DEFAULT_TRANSPORT_MODES.contains(mode.toLowerCase())) {
                return mode.toLowerCase();
            }
        }
        return "transit";
    }

    private void tryPlanRoute(OpenTripPlanVO.OpenPlanTransferVO transfer,
                              OpenTripPlanRequest.AmapPoiDTO from,
                              OpenTripPlanRequest.AmapPoiDTO to,
                              String mode) {
        if (!isAmapEnabled()
                || !StringUtils.hasText(from.getLongitude())
                || !StringUtils.hasText(from.getLatitude())
                || !StringUtils.hasText(to.getLongitude())
                || !StringUtils.hasText(to.getLatitude())) {
            transfer.setSummary("默认交通建议：可根据实际情况选择" + transfer.getRecommendedMode() + "出行");
            return;
        }
        try {
            AmapRoutePlanRequest routeRequest = new AmapRoutePlanRequest();
            routeRequest.setOriginLongitude(from.getLongitude());
            routeRequest.setOriginLatitude(from.getLatitude());
            routeRequest.setDestinationLongitude(to.getLongitude());
            routeRequest.setDestinationLatitude(to.getLatitude());
            routeRequest.setCity(transfer.getFromName());
            routeRequest.setMode(mode);
            AmapRouteVO route = amapService.planRoute(routeRequest);
            transfer.setDistance(route.getDistance());
            transfer.setDuration(route.getDuration());
            transfer.setCost(route.getCost());
            transfer.setSteps(route.getSteps());
            if (StringUtils.hasText(route.getSummary())) {
                transfer.setSummary(route.getSummary());
            }
        } catch (Exception ex) {
            log.warn("高德路线规划失败：from={}, to={}, 原因={}", from.getName(), to.getName(), sanitizeMessage(ex));
            transfer.setSummary("高德路线规划失败，可选择" + transfer.getRecommendedMode() + "出行");
        }
    }

    private List<OpenTripPlanVO.OpenDailyPlanVO> generateByAi(OpenTripPlanRequest request,
                                                                List<OpenTripPlanRequest.AmapPoiDTO> pois,
                                                                List<OpenTripPlanVO.OpenPlanTransferVO> transfers) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", aiModel());
        payload.put("messages", List.of(
                Map.of("role", "system", "content", "你是专业中文旅行规划师。请严格基于用户提供的真实 POI 数据生成路线规划，只输出 JSON 对象，不要输出 Markdown。"),
                Map.of("role", "user", "content", buildAiPrompt(request, pois, transfers))
        ));
        payload.put("temperature", 0.7);
        payload.put("stream", false);
        payload.put("response_format", Map.of("type", "json_object"));

        String requestBody = OBJECT_MAPPER.writeValueAsString(payload);
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(aiChatCompletionsUrl()))
                .timeout(Duration.ofSeconds(aiTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + aiProperties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String body = response.body();
            String detail = body != null && body.length() > 200 ? body.substring(0, 200) : body;
            log.warn("DeepSeek HTTP {}: {}", response.statusCode(), detail);
            if (response.statusCode() == 401 || response.statusCode() == 403) {
                throw new IllegalStateException("AI 服务认证失败，请检查 DeepSeek API Key 是否正确");
            }
            throw new IllegalStateException("AI 服务调用失败 (HTTP " + response.statusCode() + ")，请检查 DeepSeek Key、模型名和额度");
        }

        JsonNode root = OBJECT_MAPPER.readTree(response.body());
        String content = root.path("choices").path(0).path("message").path("content").asText();
        if (!StringUtils.hasText(content)) {
            throw new IllegalStateException("AI 返回内容为空，请检查 DeepSeek Key 和模型名");
        }

        JsonNode planNode;
        try {
            planNode = OBJECT_MAPPER.readTree(extractJsonObject(content));
        } catch (Exception ex) {
            log.warn("AI 返回格式解析失败：content preview={}", content.length() > 100 ? content.substring(0, 100) + "..." : content);
            throw new IllegalStateException("AI 返回格式解析失败，请减少地点数量后重试");
        }
        return parseAiDailyPlans(planNode, request, pois);
    }

    private List<OpenTripPlanVO.OpenDailyPlanVO> parseAiDailyPlans(JsonNode planNode,
                                                                    OpenTripPlanRequest request,
                                                                    List<OpenTripPlanRequest.AmapPoiDTO> pois) {
        List<OpenTripPlanVO.OpenDailyPlanVO> result = new ArrayList<>();
        JsonNode dailyPlansNode = planNode.path("dailyPlans");
        if (dailyPlansNode.isArray()) {
            for (int i = 0; i < dailyPlansNode.size(); i++) {
                JsonNode dayNode = dailyPlansNode.get(i);
                int dayNo = dayNode.path("dayNo").asInt(i + 1);
                if (dayNo < 1 || dayNo > request.getDays()) {
                    continue;
                }
                OpenTripPlanVO.OpenDailyPlanVO dailyPlan = new OpenTripPlanVO.OpenDailyPlanVO();
                dailyPlan.setDayNo(dayNo);
                dailyPlan.setTitle(textValue(dayNode, "title", "第 " + dayNo + " 天"));
                dailyPlan.setSummary(textValue(dayNode, "summary", ""));
                dailyPlan.setStops(parseAiStops(dayNode.path("stops"), dayNo, pois, request.getStartTime()));
                result.add(dailyPlan);
            }
        }
        if (result.isEmpty()) {
            return generateByRule(request, pois);
        }
        return result;
    }

    private List<OpenTripPlanVO.OpenPlanStopVO> parseAiStops(JsonNode stopsNode,
                                                              int dayNo,
                                                              List<OpenTripPlanRequest.AmapPoiDTO> pois,
                                                              String startTime) {
        List<OpenTripPlanVO.OpenPlanStopVO> stops = new ArrayList<>();
        if (!stopsNode.isArray()) {
            return stops;
        }

        String baseTime = StringUtils.hasText(startTime) ? startTime : "09:00";
        int[] hm = parseTime(baseTime);
        int currentMinutes = hm[0] * 60 + hm[1];

        for (int i = 0; i < stopsNode.size(); i++) {
            JsonNode stopNode = stopsNode.get(i);
            String amapPoiId = stopNode.path("amapPoiId").asText();
            OpenTripPlanRequest.AmapPoiDTO matched = pois.stream()
                    .filter(p -> p.getAmapPoiId() != null && p.getAmapPoiId().equals(amapPoiId))
                    .findFirst()
                    .orElse(null);
            if (matched == null) {
                String name = stopNode.path("name").asText();
                matched = pois.stream()
                        .filter(p -> p.getName() != null && p.getName().equals(name))
                        .findFirst()
                        .orElse(null);
            }
            if (matched == null) {
                continue;
            }

            OpenTripPlanVO.OpenPlanStopVO stop = new OpenTripPlanVO.OpenPlanStopVO();
            stop.setDayNo(dayNo);
            stop.setStopOrder(i + 1);
            stop.setAmapPoiId(matched.getAmapPoiId());
            stop.setName(matched.getName());
            stop.setAddress(matched.getAddress());
            stop.setLongitude(matched.getLongitude());
            stop.setLatitude(matched.getLatitude());
            stop.setDescription(textValue(stopNode, "description", ""));
            stop.setCheckinTip(textValue(stopNode, "checkinTip", ""));
            int stay = stopNode.path("stayMinutes").asInt(90);
            stop.setStayMinutes(stay);
            stop.setStartTime(formatTime(currentMinutes / 60, currentMinutes % 60));
            int endMinutes = currentMinutes + stay;
            stop.setEndTime(formatTime(endMinutes / 60, endMinutes % 60));
            currentMinutes = endMinutes + 30;

            stops.add(stop);
        }
        return stops;
    }

    private String buildAiPrompt(OpenTripPlanRequest request,
                                  List<OpenTripPlanRequest.AmapPoiDTO> pois,
                                  List<OpenTripPlanVO.OpenPlanTransferVO> transfers) throws Exception {
        return """
                请为用户生成中文旅行路线规划。必须只使用下面提供的真实 POI 数据，地点必须使用提供的 amapPoiId。

                用户需求：
                - 城市：%s
                - 天数：%d
                - 节奏：%s
                - 偏好：%s
                - 交通方式偏好：%s
                - 额外要求：%s
                - 每日开始时间：%s

                可用 POI 列表：
                %s

                已规划的相邻交通参考：
                %s

                只返回以下 JSON 结构，不要添加解释、Markdown 或代码块：
                {
                  "title": "行程标题",
                  "summary": "100字以内行程概述",
                  "dailyPlans": [
                    {
                      "dayNo": 1,
                      "title": "第1天标题",
                      "summary": "当天概述",
                      "stops": [
                        {
                          "amapPoiId": "高德POI ID",
                          "name": "景点名",
                          "description": "景点简介",
                          "stayMinutes": 90,
                          "checkinTip": "打卡建议"
                        }
                      ]
                    }
                  ]
                }
                """.formatted(
                request.getCityName(),
                request.getDays(),
                StringUtils.hasText(request.getPace()) ? request.getPace() : DEFAULT_PACE,
                request.getPreferences() == null ? List.of() : request.getPreferences(),
                request.getPreferredTransportModes() == null ? List.of() : request.getPreferredTransportModes(),
                StringUtils.hasText(request.getExtraRequirement()) ? request.getExtraRequirement() : "无",
                StringUtils.hasText(request.getStartTime()) ? request.getStartTime() : "09:00",
                OBJECT_MAPPER.writeValueAsString(pois),
                OBJECT_MAPPER.writeValueAsString(transfers)
        );
    }

    private List<OpenTripPlanVO.OpenPlanStopVO> extractAllStops(List<OpenTripPlanVO.OpenDailyPlanVO> dailyPlans) {
        List<OpenTripPlanVO.OpenPlanStopVO> all = new ArrayList<>();
        for (OpenTripPlanVO.OpenDailyPlanVO daily : dailyPlans) {
            if (daily.getStops() != null) {
                all.addAll(daily.getStops());
            }
        }
        return all;
    }

    private String aiModel() {
        return StringUtils.hasText(aiProperties.getModel()) ? aiProperties.getModel().trim() : "deepseek-v4-flash";
    }

    private int aiTimeoutSeconds() {
        int timeout = aiProperties.getTimeoutSeconds() == null ? 30 : aiProperties.getTimeoutSeconds();
        return Math.max(3, Math.min(timeout, 120));
    }

    private String aiChatCompletionsUrl() {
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

    private String sanitizeMessage(Exception ex) {
        String message = ex.getMessage();
        if (!StringUtils.hasText(message)) {
            return ex.getClass().getSimpleName();
        }
        return message.length() > 180 ? message.substring(0, 180) + "..." : message;
    }
}