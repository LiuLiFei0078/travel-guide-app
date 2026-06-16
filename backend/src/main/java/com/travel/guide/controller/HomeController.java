package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.common.Result;
import com.travel.guide.entity.Banner;
import com.travel.guide.entity.City;
import com.travel.guide.entity.GuideArticle;
import com.travel.guide.entity.ScenicSpot;
import com.travel.guide.entity.TravelRoute;
import com.travel.guide.service.BannerService;
import com.travel.guide.service.CityService;
import com.travel.guide.service.GuideArticleService;
import com.travel.guide.service.ScenicSpotService;
import com.travel.guide.service.TravelRouteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/home")
public class HomeController {

    private static final Logger log = LoggerFactory.getLogger(HomeController.class);

    private final BannerService bannerService;

    private final CityService cityService;

    private final ScenicSpotService scenicSpotService;

    private final GuideArticleService guideArticleService;

    private final TravelRouteService travelRouteService;

    public HomeController(BannerService bannerService,
                          CityService cityService,
                          ScenicSpotService scenicSpotService,
                          GuideArticleService guideArticleService,
                          TravelRouteService travelRouteService) {
        this.bannerService = bannerService;
        this.cityService = cityService;
        this.scenicSpotService = scenicSpotService;
        this.guideArticleService = guideArticleService;
        this.travelRouteService = travelRouteService;
    }

    @GetMapping
    public Result<Map<String, Object>> getHomeData() {
        Map<String, Object> homeData = new LinkedHashMap<>();
        homeData.put("banners", listBanners());
        homeData.put("hotCities", listHotCities());
        homeData.put("recommendSpots", listRecommendSpots());
        homeData.put("recommendGuides", listRecommendGuides());
        homeData.put("recommendRoutes", listRecommendRoutes());
        log.info("查询首页数据成功");
        return Result.success(homeData);
    }

    private java.util.List<Banner> listBanners() {
        LambdaQueryWrapper<Banner> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(Banner::getStatus, 1)
                .orderByAsc(Banner::getSort)
                .orderByDesc(Banner::getId);
        return bannerService.page(new Page<>(1, 5), queryWrapper).getRecords();
    }

    private java.util.List<City> listHotCities() {
        LambdaQueryWrapper<City> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(City::getStatus, 1)
                .orderByAsc(City::getSort)
                .orderByDesc(City::getId);
        return cityService.page(new Page<>(1, 8), queryWrapper).getRecords();
    }

    private java.util.List<ScenicSpot> listRecommendSpots() {
        LambdaQueryWrapper<ScenicSpot> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(ScenicSpot::getStatus, 1)
                .orderByAsc(ScenicSpot::getSort)
                .orderByDesc(ScenicSpot::getId);
        return scenicSpotService.page(new Page<>(1, 10), queryWrapper).getRecords();
    }

    private java.util.List<GuideArticle> listRecommendGuides() {
        LambdaQueryWrapper<GuideArticle> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(GuideArticle::getStatus, 1)
                .orderByAsc(GuideArticle::getSort)
                .orderByDesc(GuideArticle::getId);
        return guideArticleService.page(new Page<>(1, 10), queryWrapper).getRecords();
    }

    private java.util.List<TravelRoute> listRecommendRoutes() {
        LambdaQueryWrapper<TravelRoute> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(TravelRoute::getStatus, 1)
                .orderByAsc(TravelRoute::getSort)
                .orderByDesc(TravelRoute::getId);
        return travelRouteService.page(new Page<>(1, 6), queryWrapper).getRecords();
    }
}
