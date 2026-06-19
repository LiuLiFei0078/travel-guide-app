package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.guide.config.AiProperties;
import com.travel.guide.entity.City;
import com.travel.guide.entity.ScenicSpot;
import com.travel.guide.mapper.CityMapper;
import com.travel.guide.mapper.ScenicSpotMapper;
import com.travel.guide.service.AmapService;
import com.travel.guide.service.ScenicSpotService;
import com.travel.guide.vo.AmapPoiVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ScenicSpotServiceImpl extends ServiceImpl<ScenicSpotMapper, ScenicSpot> implements ScenicSpotService {

    private static final Logger log = LoggerFactory.getLogger(ScenicSpotServiceImpl.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final AmapService amapService;

    private final CityMapper cityMapper;

    private final AiProperties aiProperties;

    private final HttpClient httpClient;

    public ScenicSpotServiceImpl(AmapService amapService, CityMapper cityMapper, AiProperties aiProperties) {
        this.amapService = amapService;
        this.cityMapper = cityMapper;
        this.aiProperties = aiProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    @Override
    public void completeSpotGeoIfMissing(ScenicSpot spot, String cityName) {
        if (spot == null) {
            return;
        }

        // 如果已经有经纬度，不需要补全
        if (spot.getLongitude() != null && spot.getLatitude() != null) {
            return;
        }

        // 景点名称必须存在
        if (!StringUtils.hasText(spot.getName())) {
            log.warn("景点名称为空，无法补全经纬度：spotId={}", spot.getId());
            return;
        }

        log.info("景点缺少经纬度，尝试通过高德 POI 搜索补全：spotId={}, spotName={}, cityName={}",
                spot.getId(), spot.getName(), cityName);

        try {
            // 调用高德 POI 搜索
            String keyword = spot.getName();
            List<AmapPoiVO> pois = amapService.searchPois(keyword, cityName);

            if (pois == null || pois.isEmpty()) {
                log.warn("高德 POI 搜索未返回结果：keyword={}, city={}", keyword, cityName);
                return;
            }

            // 取第一个 POI 结果
            AmapPoiVO poi = pois.get(0);

            // 解析经纬度
            String longitudeStr = poi.getLongitude();
            String latitudeStr = poi.getLatitude();

            if (!StringUtils.hasText(longitudeStr) || !StringUtils.hasText(latitudeStr)) {
                log.warn("高德 POI 返回的经纬度为空：poiId={}, name={}", poi.getAmapPoiId(), poi.getName());
                return;
            }

            // 转换为 BigDecimal 并保存
            BigDecimal longitude = new BigDecimal(longitudeStr);
            BigDecimal latitude = new BigDecimal(latitudeStr);

            spot.setLongitude(longitude);
            spot.setLatitude(latitude);
            spot.setAmapPoiId(poi.getAmapPoiId());

            // 如果地址为空，用高德返回的地址补充
            if (!StringUtils.hasText(spot.getAddress()) && StringUtils.hasText(poi.getAddress())) {
                spot.setAddress(poi.getAddress());
            }

            // 如果格式化地址为空，用高德返回的地址补充
            if (!StringUtils.hasText(spot.getFormattedAddress()) && StringUtils.hasText(poi.getAddress())) {
                spot.setFormattedAddress(poi.getAddress());
            }

            // 只有在景点已保存（id 不为空）时才更新数据库
            if (spot.getId() != null) {
                updateById(spot);
                log.info("景点经纬度补全成功：spotId={}, longitude={}, latitude={}, amapPoiId={}",
                        spot.getId(), longitude, latitude, poi.getAmapPoiId());
            } else {
                log.info("景点经纬度补全成功（未保存到数据库）：longitude={}, latitude={}, amapPoiId={}",
                        longitude, latitude, poi.getAmapPoiId());
            }

        } catch (IllegalStateException ex) {
            // 高德服务未启用或调用失败，记录警告但不抛异常
            log.warn("景点经纬度补全失败（高德服务异常）：spotId={}, reason={}", spot.getId(), ex.getMessage());
        } catch (Exception ex) {
            log.warn("景点经纬度补全异常：spotId={}, reason={}", spot.getId(), ex.getMessage());
        }
    }

    @Override
    public ScenicSpot findByCityIdAndName(Long cityId, String name) {
        if (cityId == null || !StringUtils.hasText(name)) {
            return null;
        }
        LambdaQueryWrapper<ScenicSpot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ScenicSpot::getCityId, cityId)
                .likeRight(ScenicSpot::getName, name)
                .or()
                .eq(ScenicSpot::getCityId, cityId)
                .like(ScenicSpot::getName, name)
                .last("LIMIT 1");
        List<ScenicSpot> spots = list(wrapper);
        if (spots != null && !spots.isEmpty()) {
            return spots.get(0);
        }
        return null;
    }

    @Override
    public ScenicSpot findByCityNameAndName(String cityName, String name) {
        if (!StringUtils.hasText(cityName) || !StringUtils.hasText(name)) {
            return null;
        }

        // 先查询城市ID
        LambdaQueryWrapper<City> cityWrapper = new LambdaQueryWrapper<>();
        cityWrapper.likeRight(City::getName, cityName).last("LIMIT 1");
        City city = cityMapper.selectOne(cityWrapper);

        if (city == null) {
            log.warn("未找到城市：{}", cityName);
            return null;
        }

        // 根据城市ID和景点名称查询景点
        LambdaQueryWrapper<ScenicSpot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ScenicSpot::getCityId, city.getId())
                .and(w -> w.likeRight(ScenicSpot::getName, name)
                        .or()
                        .like(ScenicSpot::getName, name))
                .last("LIMIT 1");
        List<ScenicSpot> spots = list(wrapper);
        if (spots != null && !spots.isEmpty()) {
            return spots.get(0);
        }
        return null;
    }

    @Override
    public List<ScenicSpot> findByCityIdAndNames(Long cityId, List<String> names) {
        if (cityId == null || names == null || names.isEmpty()) {
            return new ArrayList<>();
        }
        LambdaQueryWrapper<ScenicSpot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ScenicSpot::getCityId, cityId)
                .in(names.size() <= 10, ScenicSpot::getName, names)
                .or()
                .eq(ScenicSpot::getCityId, cityId)
                .likeRight(true, ScenicSpot::getName, names.stream().filter(StringUtils::hasText).collect(Collectors.joining("|")))
                .last("LIMIT " + names.size());
        return list(wrapper);
    }

    @Override
    public ScenicSpot completeSpotInfoIfMissing(ScenicSpot spot, String cityName) {
        if (spot == null) {
            return spot;
        }
        if (!StringUtils.hasText(spot.getName())) {
            log.warn("景点名称为空，跳过信息补全");
            return spot;
        }

        // 1. 高德补全经纬度和地址
        completeSpotGeoIfMissing(spot, cityName);

        // 2. 检查是否需要 AI 补全
        boolean needsAiCompletion = !StringUtils.hasText(spot.getOpenTime())
                || !StringUtils.hasText(spot.getTicketPrice())
                || !StringUtils.hasText(spot.getDescription())
                || !StringUtils.hasText(spot.getTips());

        if (!needsAiCompletion) {
            log.info("景点信息已完整，跳过 AI 补全：spotId={}", spot.getId());
            return spot;
        }

        if (!isAiEnabled()) {
            log.info("AI 未启用，跳过文本信息补全：spotId={}", spot.getId());
            return spot;
        }

        // 3. AI 补全开放时间、票价、介绍、提示
        completeSpotTextInfoByAi(spot, cityName);

        return spot;
    }

    private void completeSpotTextInfoByAi(ScenicSpot spot, String cityName) {
        if (spot == null || !StringUtils.hasText(spot.getName())) {
            return;
        }

        log.info("AI 补全景点文本信息：spotId={}, name={}", spot.getId(), spot.getName());

        try {
            String prompt = buildSpotCompletionPrompt(spot, cityName);
            String response = callAiChat(prompt);

            if (!StringUtils.hasText(response)) {
                log.warn("AI 返回内容为空：spotId={}", spot.getId());
                return;
            }

            JsonNode resultNode = parseAiJsonResponse(response);
            if (resultNode == null) {
                log.warn("AI 返回内容解析失败：spotId={}", spot.getId());
                return;
            }

            // 只填充原本为空的字段
            if (!StringUtils.hasText(spot.getOpenTime())) {
                String openTime = textValue(resultNode, "openTime");
                if (StringUtils.hasText(openTime)) {
                    spot.setOpenTime(openTime);
                    log.info("AI 补全开放时间：{}", openTime);
                }
            }

            if (!StringUtils.hasText(spot.getTicketPrice())) {
                String ticketPrice = textValue(resultNode, "ticketPrice");
                if (StringUtils.hasText(ticketPrice)) {
                    spot.setTicketPrice(ticketPrice);
                    log.info("AI 补全门票价格：{}", ticketPrice);
                }
            }

            if (!StringUtils.hasText(spot.getDescription())) {
                String description = textValue(resultNode, "description");
                if (StringUtils.hasText(description)) {
                    spot.setDescription(description);
                    log.info("AI 补全景点介绍，长度={}", description.length());
                }
            }

            if (!StringUtils.hasText(spot.getTips())) {
                String tips = textValue(resultNode, "tips");
                if (StringUtils.hasText(tips)) {
                    spot.setTips(tips);
                    log.info("AI 补全游玩提示，长度={}", tips.length());
                }
            }

            // 只有在景点已保存（id 不为空）时才更新数据库
            if (spot.getId() != null) {
                updateById(spot);
                log.info("AI 景点信息补全完成：spotId={}", spot.getId());
            } else {
                log.info("AI 景点信息补全完成（未保存到数据库）");
            }

        } catch (Exception ex) {
            log.warn("AI 景点信息补全失败：spotId={}, reason={}", spot.getId(), sanitizeExceptionMessage(ex));
        }
    }

    private String buildSpotCompletionPrompt(ScenicSpot spot, String cityName) {
        String address = StringUtils.hasText(spot.getAddress()) ? spot.getAddress()
                : StringUtils.hasText(spot.getFormattedAddress()) ? spot.getFormattedAddress()
                : "未知地址";
        return """
                请根据城市和景点名称，生成景点基础信息，用于旅游攻略 App 后台录入。

                城市：%s
                景点：%s
                地址：%s

                只返回 JSON，不要返回 Markdown，不要解释。

                JSON 格式：
                {
                  "openTime": "开放时间，无法确定则写以景区公告为准",
                  "ticketPrice": "门票价格，无法确定则写以景区公告为准",
                  "description": "100到180字景点介绍",
                  "tips": "50到100字游玩提示"
                }
                """.formatted(cityName, spot.getName(), address);
    }

    private String callAiChat(String prompt) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", aiModel());
        payload.put("messages", List.of(
                Map.of("role", "user", "content", prompt)
        ));
        payload.put("temperature", 0.7);
        payload.put("stream", false);

        String requestBody = OBJECT_MAPPER.writeValueAsString(payload);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(chatCompletionsUrl()))
                .timeout(Duration.ofSeconds(aiTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + aiProperties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("AI HTTP status " + response.statusCode());
        }

        JsonNode root = OBJECT_MAPPER.readTree(response.body());
        String content = root.path("choices").path(0).path("message").path("content").asText();
        if (!StringUtils.hasText(content)) {
            throw new IllegalStateException("AI response content is empty");
        }
        return content;
    }

    private JsonNode parseAiJsonResponse(String content) {
        try {
            String text = content.trim();
            if (text.startsWith("```")) {
                text = text.replaceFirst("^```(?:json)?\\s*", "");
                text = text.replaceFirst("\\s*```$", "");
            }
            int start = text.indexOf('{');
            int end = text.lastIndexOf('}');
            if (start < 0 || end <= start) {
                return null;
            }
            return OBJECT_MAPPER.readTree(text.substring(start, end + 1));
        } catch (Exception ex) {
            log.warn("AI JSON 解析失败：{}", sanitizeExceptionMessage(ex));
            return null;
        }
    }

    private String textValue(JsonNode node, String field) {
        if (node == null || !node.has(field)) {
            return null;
        }
        String value = node.path(field).asText();
        return StringUtils.hasText(value) ? value : null;
    }

    private boolean isAiEnabled() {
        return Boolean.TRUE.equals(aiProperties.getEnabled()) && StringUtils.hasText(aiProperties.getApiKey());
    }

    private String aiModel() {
        return StringUtils.hasText(aiProperties.getModel()) ? aiProperties.getModel().trim() : "deepseek-v4-flash";
    }

    private int aiTimeoutSeconds() {
        int timeout = aiProperties.getTimeoutSeconds() == null ? 30 : aiProperties.getTimeoutSeconds();
        return Math.max(10, Math.min(timeout, 60));
    }

    private String chatCompletionsUrl() {
        String baseUrl = StringUtils.hasText(aiProperties.getBaseUrl())
                ? aiProperties.getBaseUrl().trim()
                : "https://api.deepseek.com";
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl.endsWith("/chat/completions") ? baseUrl : baseUrl + "/chat/completions";
    }

    private String sanitizeExceptionMessage(Exception ex) {
        String message = ex.getMessage();
        if (!StringUtils.hasText(message)) {
            return ex.getClass().getSimpleName();
        }
        return message.length() > 200 ? message.substring(0, 200) + "..." : message;
    }
}
