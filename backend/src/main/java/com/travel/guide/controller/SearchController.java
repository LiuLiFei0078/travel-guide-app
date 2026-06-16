package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.common.Result;
import com.travel.guide.entity.City;
import com.travel.guide.entity.GuideArticle;
import com.travel.guide.entity.ScenicSpot;
import com.travel.guide.entity.TravelRoute;
import com.travel.guide.service.CityService;
import com.travel.guide.service.GuideArticleService;
import com.travel.guide.service.ScenicSpotService;
import com.travel.guide.service.TravelRouteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private static final Logger log = LoggerFactory.getLogger(SearchController.class);

    private static final int DEFAULT_LIMIT = 10;

    private static final int MAX_LIMIT = 20;

    private static final Set<String> ALLOWED_TYPES = Set.of("all", "city", "spot", "guide", "route");

    private final CityService cityService;

    private final ScenicSpotService scenicSpotService;

    private final GuideArticleService guideArticleService;

    private final TravelRouteService travelRouteService;

    public SearchController(CityService cityService,
                            ScenicSpotService scenicSpotService,
                            GuideArticleService guideArticleService,
                            TravelRouteService travelRouteService) {
        this.cityService = cityService;
        this.scenicSpotService = scenicSpotService;
        this.guideArticleService = guideArticleService;
        this.travelRouteService = travelRouteService;
    }

    @GetMapping
    public Result<Map<String, Object>> search(@RequestParam String keyword,
                                              @RequestParam(defaultValue = "all") String type,
                                              @RequestParam(defaultValue = "10") Integer limit) {
        if (!StringUtils.hasText(keyword)) {
            return Result.fail("搜索关键词不能为空");
        }

        String searchType = StringUtils.hasText(type) ? type.trim().toLowerCase(Locale.ROOT) : "all";
        if (!ALLOWED_TYPES.contains(searchType)) {
            return Result.fail("搜索类型不正确");
        }

        String searchKeyword = keyword.trim();
        int searchLimit = normalizeLimit(limit);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("keyword", searchKeyword);
        data.put("type", searchType);
        data.put("cities", shouldSearch(searchType, "city") ? searchCities(searchKeyword, searchLimit) : Collections.emptyList());
        data.put("spots", shouldSearch(searchType, "spot") ? searchSpots(searchKeyword, searchLimit) : Collections.emptyList());
        data.put("guides", shouldSearch(searchType, "guide") ? searchGuides(searchKeyword, searchLimit) : Collections.emptyList());
        data.put("routes", shouldSearch(searchType, "route") ? searchRoutes(searchKeyword, searchLimit) : Collections.emptyList());
        log.info("查询搜索结果：keyword={}, type={}", searchKeyword, searchType);
        return Result.success(data);
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    private boolean shouldSearch(String type, String targetType) {
        return "all".equals(type) || targetType.equals(type);
    }

    private List<City> searchCities(String keyword, int limit) {
        LambdaQueryWrapper<City> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(City::getStatus, 1)
                .like(City::getName, keyword)
                .orderByAsc(City::getSort)
                .orderByDesc(City::getId);
        return cityService.page(new Page<>(1, limit), queryWrapper).getRecords();
    }

    private List<ScenicSpot> searchSpots(String keyword, int limit) {
        LambdaQueryWrapper<ScenicSpot> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(ScenicSpot::getStatus, 1)
                .and(wrapper -> wrapper
                        .like(ScenicSpot::getName, keyword)
                        .or()
                        .like(ScenicSpot::getAddress, keyword))
                .orderByAsc(ScenicSpot::getSort)
                .orderByDesc(ScenicSpot::getId);
        return scenicSpotService.page(new Page<>(1, limit), queryWrapper).getRecords();
    }

    private List<GuideArticle> searchGuides(String keyword, int limit) {
        LambdaQueryWrapper<GuideArticle> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(GuideArticle::getStatus, 1)
                .and(wrapper -> wrapper
                        .like(GuideArticle::getTitle, keyword)
                        .or()
                        .like(GuideArticle::getSummary, keyword)
                        .or()
                        .like(GuideArticle::getTags, keyword))
                .orderByAsc(GuideArticle::getSort)
                .orderByDesc(GuideArticle::getId);
        return guideArticleService.page(new Page<>(1, limit), queryWrapper).getRecords();
    }

    private List<TravelRoute> searchRoutes(String keyword, int limit) {
        LambdaQueryWrapper<TravelRoute> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(TravelRoute::getStatus, 1)
                .and(wrapper -> wrapper
                        .like(TravelRoute::getTitle, keyword)
                        .or()
                        .like(TravelRoute::getSummary, keyword))
                .orderByAsc(TravelRoute::getSort)
                .orderByDesc(TravelRoute::getId);
        return travelRouteService.page(new Page<>(1, limit), queryWrapper).getRecords();
    }
}
