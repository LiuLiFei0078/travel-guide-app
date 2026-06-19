package com.travel.guide.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.guide.config.AmapProperties;
import com.travel.guide.dto.AmapRoutePlanRequest;
import com.travel.guide.service.AmapService;
import com.travel.guide.vo.AmapGeoVO;
import com.travel.guide.vo.AmapPoiVO;
import com.travel.guide.vo.AmapRouteVO;
import com.travel.guide.vo.AmapTipVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class AmapServiceImpl implements AmapService {

    private static final Logger log = LoggerFactory.getLogger(AmapServiceImpl.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final Set<String> SUPPORTED_MODES = Set.of("driving", "walking", "bicycling", "transit");

    private static final String AMAP_KEY_PLATFORM_MISMATCH = "USERKEY_PLAT_NOMATCH";

    private static final String AMAP_KEY_PLATFORM_MISMATCH_TIP =
            "高德 Web 服务 Key 类型不匹配，请确认 AMAP_WEB_SERVICE_KEY 使用的是高德控制台的 Web服务 Key，不是 Web端(JS API) Key。";

    private static final String AMAP_QPS_LIMIT = "CUQPS_HAS_EXCEEDED_THE_LIMIT";

    private static final String AMAP_QPS_LIMIT_TIP =
            "高德接口请求过快，请稍后重试或减少搜索地点数量。";

    private final AmapProperties amapProperties;

    private final HttpClient httpClient;

    public AmapServiceImpl(AmapProperties amapProperties) {
        this.amapProperties = amapProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(amapProperties.getTimeoutSeconds() == null ? 15 : amapProperties.getTimeoutSeconds()))
                .build();
    }

    @Override
    public List<AmapPoiVO> searchPois(String keyword, String city) {
        if (!StringUtils.hasText(keyword)) {
            throw new IllegalArgumentException("搜索关键词不能为空");
        }
        if (!isAmapEnabled()) {
            log.info("高德 Web 服务未启用，跳过调用");
            throw new IllegalStateException("未配置高德 Web 服务 Key");
        }

        log.info("高德 POI 搜索：keyword={}, city={}", keyword, city);

        try {
            String url = buildPoiSearchUrl(keyword, city);
            String responseBody = executeGetRequest(url);
            JsonNode root = OBJECT_MAPPER.readTree(responseBody);

            String status = root.path("status").asText();
            if (!"1".equals(status)) {
                String info = root.path("info").asText();
                log.warn("高德 POI 搜索失败：status={}, info={}", status, info);
                throw new IllegalStateException(buildAmapErrorMessage(info));
            }

            List<AmapPoiVO> pois = parsePoiList(root.path("pois"));
            log.info("高德 POI 搜索成功：返回数量={}", pois.size());
            return pois;
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("高德 POI 搜索异常：原因={}", sanitizeExceptionMessage(ex));
            throw new IllegalStateException("高德 POI 搜索异常：" + sanitizeExceptionMessage(ex));
        }
    }

    @Override
    public AmapGeoVO geocode(String address, String city) {
        if (!StringUtils.hasText(address)) {
            throw new IllegalArgumentException("地址不能为空");
        }
        if (!isAmapEnabled()) {
            log.info("高德 Web 服务未启用，跳过调用");
            throw new IllegalStateException("未配置高德 Web 服务 Key");
        }

        log.info("高德地理编码：address={}, city={}", address, city);

        try {
            String url = buildGeocodeUrl(address, city);
            String responseBody = executeGetRequest(url);
            JsonNode root = OBJECT_MAPPER.readTree(responseBody);

            String status = root.path("status").asText();
            if (!"1".equals(status)) {
                String info = root.path("info").asText();
                log.warn("高德地理编码失败：status={}, info={}", status, info);
                throw new IllegalStateException(buildAmapErrorMessage(info));
            }

            JsonNode geocodes = root.path("geocodes");
            if (!geocodes.isArray() || geocodes.size() == 0) {
                log.warn("高德地理编码未返回结果");
                throw new IllegalStateException("未找到匹配的地理编码结果");
            }

            AmapGeoVO geoVO = parseGeoCode(geocodes.get(0));
            log.info("高德地理编码成功：longitude={}, latitude={}", geoVO.getLongitude(), geoVO.getLatitude());
            return geoVO;
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("高德地理编码异常：原因={}", sanitizeExceptionMessage(ex));
            throw new IllegalStateException("高德地理编码异常：" + sanitizeExceptionMessage(ex));
        }
    }

    @Override
    public AmapRouteVO planRoute(AmapRoutePlanRequest request) {
        validateRouteRequest(request);
        if (!isAmapEnabled()) {
            log.info("高德 Web 服务未启用，跳过调用");
            throw new IllegalStateException("未配置高德 Web 服务 Key");
        }

        String mode = request.getMode();
        log.info("高德路线规划：mode={}", mode);

        try {
            String url = buildRouteUrl(request);
            String responseBody = executeGetRequest(url);
            JsonNode root = OBJECT_MAPPER.readTree(responseBody);

            String status = root.path("status").asText();
            if (!"1".equals(status)) {
                String info = root.path("info").asText();
                log.warn("高德路线规划失败：status={}, info={}", status, info);
                throw new IllegalStateException(buildAmapErrorMessage(info));
            }

            AmapRouteVO routeVO = parseRouteResult(root, mode);
            log.info("高德路线规划成功：distance={}, duration={}", routeVO.getDistance(), routeVO.getDuration());
            return routeVO;
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("高德路线规划异常：原因={}", sanitizeExceptionMessage(ex));
            throw new IllegalStateException("高德路线规划异常：" + sanitizeExceptionMessage(ex));
        }
    }

    @Override
    public List<AmapTipVO> searchTips(String keyword, String city) {
        if (!StringUtils.hasText(keyword)) {
            throw new IllegalArgumentException("搜索关键词不能为空");
        }
        if (!isAmapEnabled()) {
            log.info("高德 Web 服务未启用，跳过调用");
            throw new IllegalStateException("未配置高德 Web 服务 Key");
        }

        log.info("高德输入提示：keyword={}, city={}", keyword, city);

        try {
            String url = buildTipsUrl(keyword, city);
            String responseBody = executeGetRequest(url);
            JsonNode root = OBJECT_MAPPER.readTree(responseBody);

            String status = root.path("status").asText();
            if (!"1".equals(status)) {
                String info = root.path("info").asText();
                log.warn("高德输入提示失败：status={}, info={}", status, info);
                throw new IllegalStateException(buildAmapErrorMessage(info));
            }

            List<AmapTipVO> tips = parseTips(root.path("tips"));
            log.info("高德输入提示成功：返回数量={}", tips.size());
            return tips;
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("高德输入提示异常：原因={}", sanitizeExceptionMessage(ex));
            throw new IllegalStateException("高德输入提示异常：" + sanitizeExceptionMessage(ex));
        }
    }

    private boolean isAmapEnabled() {
        return Boolean.TRUE.equals(amapProperties.getEnabled()) && StringUtils.hasText(amapProperties.getWebServiceKey());
    }

    private String buildAmapErrorMessage(String info) {
        if (info != null && info.contains(AMAP_KEY_PLATFORM_MISMATCH)) {
            return AMAP_KEY_PLATFORM_MISMATCH_TIP;
        }
        if (info != null && info.contains(AMAP_QPS_LIMIT)) {
            return AMAP_QPS_LIMIT_TIP;
        }
        return "高德 API 错误：" + info;
    }

    private void validateRouteRequest(AmapRoutePlanRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("路线规划请求不能为空");
        }
        if (!StringUtils.hasText(request.getOriginLongitude()) || !StringUtils.hasText(request.getOriginLatitude())) {
            throw new IllegalArgumentException("起点坐标不能为空");
        }
        if (!StringUtils.hasText(request.getDestinationLongitude()) || !StringUtils.hasText(request.getDestinationLatitude())) {
            throw new IllegalArgumentException("终点坐标不能为空");
        }
        if (!StringUtils.hasText(request.getMode())) {
            throw new IllegalArgumentException("交通方式不能为空");
        }
        if (!SUPPORTED_MODES.contains(request.getMode().toLowerCase())) {
            throw new IllegalArgumentException("不支持的交通方式");
        }
    }

    private String buildPoiSearchUrl(String keyword, String city) {
        StringBuilder url = new StringBuilder(getBaseUrl())
                .append("/v3/place/text?key=").append(amapProperties.getWebServiceKey())
                .append("&keywords=").append(encodeUrl(keyword))
                .append("&output=JSON");
        if (StringUtils.hasText(city)) {
            url.append("&city=").append(encodeUrl(city));
        }
        return url.toString();
    }

    private String buildGeocodeUrl(String address, String city) {
        StringBuilder url = new StringBuilder(getBaseUrl())
                .append("/v3/geocode/geo?key=").append(amapProperties.getWebServiceKey())
                .append("&address=").append(encodeUrl(address))
                .append("&output=JSON");
        if (StringUtils.hasText(city)) {
            url.append("&city=").append(encodeUrl(city));
        }
        return url.toString();
    }

    private String buildRouteUrl(AmapRoutePlanRequest request) {
        String mode = request.getMode().toLowerCase();
        String origin = request.getOriginLongitude() + "," + request.getOriginLatitude();
        String destination = request.getDestinationLongitude() + "," + request.getDestinationLatitude();

        StringBuilder url = new StringBuilder(getBaseUrl());

        switch (mode) {
            case "driving" -> url.append("/v3/direction/driving");
            case "walking" -> url.append("/v3/direction/walking");
            case "bicycling" -> url.append("/v4/direction/bicycling");
            case "transit" -> url.append("/v3/direction/transit/integrated");
            default -> throw new IllegalArgumentException("不支持的交通方式");
        }

        url.append("?key=").append(amapProperties.getWebServiceKey())
                .append("&origin=").append(encodeUrl(origin))
                .append("&destination=").append(encodeUrl(destination))
                .append("&output=JSON");

        if ("transit".equals(mode) && StringUtils.hasText(request.getCity())) {
            url.append("&city=").append(encodeUrl(request.getCity()));
        }

        return url.toString();
    }

    private String buildTipsUrl(String keyword, String city) {
        StringBuilder url = new StringBuilder(getBaseUrl())
                .append("/v3/assistant/inputtips?key=").append(amapProperties.getWebServiceKey())
                .append("&keywords=").append(encodeUrl(keyword))
                .append("&output=JSON");
        if (StringUtils.hasText(city)) {
            url.append("&city=").append(encodeUrl(city));
        }
        return url.toString();
    }

    private String getBaseUrl() {
        String baseUrl = amapProperties.getBaseUrl();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl;
    }

    private String executeGetRequest(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(amapProperties.getTimeoutSeconds() == null ? 15 : amapProperties.getTimeoutSeconds()))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("高德 HTTP 状态码：" + response.statusCode());
        }

        return response.body();
    }

    private List<AmapPoiVO> parsePoiList(JsonNode poisNode) {
        List<AmapPoiVO> pois = new ArrayList<>();
        if (!poisNode.isArray()) {
            return pois;
        }

        for (JsonNode poiNode : poisNode) {
            AmapPoiVO poiVO = new AmapPoiVO();
            poiVO.setAmapPoiId(poiNode.path("id").asText());
            poiVO.setName(poiNode.path("name").asText());
            poiVO.setType(poiNode.path("type").asText());
            poiVO.setAddress(poiNode.path("address").asText());
            poiVO.setProvince(poiNode.path("pname").asText());
            poiVO.setCity(poiNode.path("cityname").asText());
            poiVO.setDistrict(poiNode.path("adname").asText());

            String location = poiNode.path("location").asText();
            if (StringUtils.hasText(location) && location.contains(",")) {
                String[] parts = location.split(",");
                if (parts.length >= 2) {
                    poiVO.setLongitude(parts[0]);
                    poiVO.setLatitude(parts[1]);
                }
            }

            poiVO.setTel(poiNode.path("tel").asText());
            poiVO.setBusinessArea(poiNode.path("business_area").asText());
            poiVO.setFormattedAddress(poiNode.path("formatted_address").asText());

            pois.add(poiVO);
        }

        return pois;
    }

    private List<AmapTipVO> parseTips(JsonNode tipsNode) {
        List<AmapTipVO> tips = new ArrayList<>();
        if (!tipsNode.isArray()) {
            return tips;
        }

        for (JsonNode tipNode : tipsNode) {
            AmapTipVO tipVO = new AmapTipVO();
            tipVO.setName(tipNode.path("name").asText());
            tipVO.setDistrict(tipNode.path("district").asText());
            tipVO.setAdcode(tipNode.path("adcode").asText());
            tipVO.setAddress(tipNode.path("address").asText());
            tipVO.setLocation(tipNode.path("location").asText());
            tips.add(tipVO);
        }

        return tips;
    }

    private AmapGeoVO parseGeoCode(JsonNode geocodeNode) {
        AmapGeoVO geoVO = new AmapGeoVO();
        geoVO.setFormattedAddress(geocodeNode.path("formatted_address").asText());
        geoVO.setProvince(geocodeNode.path("province").asText());
        geoVO.setCity(geocodeNode.path("city").asText());
        geoVO.setDistrict(geocodeNode.path("district").asText());

        String location = geocodeNode.path("location").asText();
        if (StringUtils.hasText(location) && location.contains(",")) {
            String[] parts = location.split(",");
            if (parts.length >= 2) {
                geoVO.setLongitude(parts[0]);
                geoVO.setLatitude(parts[1]);
            }
        }

        return geoVO;
    }

    private AmapRouteVO parseRouteResult(JsonNode root, String mode) {
        AmapRouteVO routeVO = new AmapRouteVO();
        routeVO.setMode(mode);

        JsonNode routeNode = root.path("route");
        JsonNode pathsNode = routeNode.path("paths");

        if (!pathsNode.isArray() || pathsNode.size() == 0) {
            return routeVO;
        }

        JsonNode pathNode = pathsNode.get(0);

        routeVO.setDistance(pathNode.path("distance").asText());
        routeVO.setDuration(pathNode.path("duration").asText());

        if ("driving".equals(mode)) {
            routeVO.setCost(pathNode.path("cost").asText());
        }

        routeVO.setSummary(pathNode.path("summary").asText());

        List<String> steps = new ArrayList<>();
        JsonNode stepsNode = pathNode.path("steps");
        if (stepsNode.isArray()) {
            for (JsonNode stepNode : stepsNode) {
                String instruction = stepNode.path("instruction").asText();
                if (StringUtils.hasText(instruction)) {
                    steps.add(instruction);
                }
            }
        }
        routeVO.setSteps(steps);

        return routeVO;
    }

    private String encodeUrl(String value) {
        try {
            return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8.toString())
                    .replace("+", "%20");
        } catch (Exception ex) {
            return value;
        }
    }

    private String sanitizeExceptionMessage(Exception ex) {
        String message = ex.getMessage();
        if (!StringUtils.hasText(message)) {
            return ex.getClass().getSimpleName();
        }
        return message.length() > 180 ? message.substring(0, 180) + "..." : message;
    }
}