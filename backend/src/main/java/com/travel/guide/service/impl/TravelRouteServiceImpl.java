package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.guide.dto.SaveOfficialRouteFromAiRequest;
import com.travel.guide.entity.City;
import com.travel.guide.entity.RouteDetail;
import com.travel.guide.entity.ScenicSpot;
import com.travel.guide.entity.TravelRoute;
import com.travel.guide.mapper.RouteDetailMapper;
import com.travel.guide.mapper.TravelRouteMapper;
import com.travel.guide.service.CityService;
import com.travel.guide.service.ScenicSpotService;
import com.travel.guide.service.TravelRouteService;
import com.travel.guide.utils.AdminAuthUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class TravelRouteServiceImpl extends ServiceImpl<TravelRouteMapper, TravelRoute> implements TravelRouteService {

    private static final Logger log = LoggerFactory.getLogger(TravelRouteServiceImpl.class);

    private final RouteDetailMapper routeDetailMapper;

    private final AdminAuthUtils adminAuthUtils;

    private final ScenicSpotService scenicSpotService;

    private final CityService cityService;

    public TravelRouteServiceImpl(RouteDetailMapper routeDetailMapper,
                                  AdminAuthUtils adminAuthUtils,
                                  ScenicSpotService scenicSpotService,
                                  CityService cityService) {
        this.routeDetailMapper = routeDetailMapper;
        this.adminAuthUtils = adminAuthUtils;
        this.scenicSpotService = scenicSpotService;
        this.cityService = cityService;
    }

    @Override
    @Transactional
    public Long saveOfficialRouteFromAi(SaveOfficialRouteFromAiRequest request) {
        if (request.getAdminUserId() == null) {
            throw new IllegalArgumentException("管理员ID不能为空");
        }
        if (!adminAuthUtils.isAdmin(request.getAdminUserId())) {
            throw new IllegalArgumentException("权限不足，仅管理员可保存官方路线");
        }

        String title = request.getTitle();
        if (!StringUtils.hasText(title)) {
            title = (request.getCityName() != null ? request.getCityName() : "未知城市")
                    + (request.getDays() != null ? request.getDays() : 0) + "天官方路线";
        }

        TravelRoute route = new TravelRoute();
        route.setCityId(request.getCityId());
        route.setTitle(title);
        route.setCoverImage(request.getCoverImage());
        route.setSummary(request.getSummary());
        route.setDays(request.getDays());
        route.setSort(0);
        route.setStatus(1);
        baseMapper.insert(route);

        log.info("管理员保存AI官方路线：routeId={}, adminUserId={}, title={}", route.getId(), request.getAdminUserId(), title);

        // 获取城市名用于高德搜索
        String cityName = request.getCityName();
        if (!StringUtils.hasText(cityName) && request.getCityId() != null) {
            City city = cityService.getById(request.getCityId());
            if (city != null) {
                cityName = city.getName();
            }
        }

        int globalSort = 0;
        if (request.getAllStops() != null) {
            for (SaveOfficialRouteFromAiRequest.OpenPlanStopDTO stopDTO : request.getAllStops()) {
                if (stopDTO == null || !StringUtils.hasText(stopDTO.getName())) {
                    continue;
                }
                globalSort++;
                RouteDetail detail = new RouteDetail();
                detail.setRouteId(route.getId());
                detail.setDayNo(stopDTO.getDayNo());
                detail.setSort(stopDTO.getStopOrder() != null ? stopDTO.getStopOrder() : globalSort);
                detail.setTitle(stopDTO.getName());
                detail.setDescription(stopDTO.getDescription());
                detail.setSpotId(stopDTO.getSpotId());
                detail.setAmapPoiId(stopDTO.getAmapPoiId());
                detail.setLongitude(stopDTO.getLongitude());
                detail.setLatitude(stopDTO.getLatitude());
                detail.setAddress(stopDTO.getAddress());
                detail.setImageUrl(stopDTO.getImageUrl());
                detail.setCheckinTip(stopDTO.getCheckinTip());

                // 如果有 spotId，尝试补全景点经纬度并同步到 route_detail
                if (stopDTO.getSpotId() != null) {
                    ScenicSpot spot = scenicSpotService.getById(stopDTO.getSpotId());
                    if (spot != null) {
                        // 补全景点经纬度（如果缺失）
                        scenicSpotService.completeSpotGeoIfMissing(spot, cityName);

                        // 同步景点数据到 route_detail
                        if (spot.getLongitude() != null && detail.getLongitude() == null) {
                            detail.setLongitude(String.valueOf(spot.getLongitude()));
                        }
                        if (spot.getLatitude() != null && detail.getLatitude() == null) {
                            detail.setLatitude(String.valueOf(spot.getLatitude()));
                        }
                        if (StringUtils.hasText(spot.getAmapPoiId()) && !StringUtils.hasText(detail.getAmapPoiId())) {
                            detail.setAmapPoiId(spot.getAmapPoiId());
                        }
                        if (StringUtils.hasText(spot.getAddress()) && !StringUtils.hasText(detail.getAddress())) {
                            detail.setAddress(spot.getAddress());
                        }
                        if (StringUtils.hasText(spot.getCoverImage()) && !StringUtils.hasText(detail.getImageUrl())) {
                            detail.setImageUrl(spot.getCoverImage());
                        }
                    }
                } else if (StringUtils.hasText(stopDTO.getName()) && request.getCityId() != null) {
                    // 如果没有 spotId 但有景点名称，根据名称匹配 scenic_spot 并补全经纬度
                    ScenicSpot spot = scenicSpotService.findByCityIdAndName(request.getCityId(), stopDTO.getName());
                    if (spot != null) {
                        // 补全景点经纬度（如果缺失）
                        scenicSpotService.completeSpotGeoIfMissing(spot, cityName);

                        // 同步景点数据到 route_detail
                        if (spot.getLongitude() != null) {
                            detail.setLongitude(String.valueOf(spot.getLongitude()));
                        }
                        if (spot.getLatitude() != null) {
                            detail.setLatitude(String.valueOf(spot.getLatitude()));
                        }
                        if (StringUtils.hasText(spot.getAmapPoiId())) {
                            detail.setAmapPoiId(spot.getAmapPoiId());
                        }
                        if (StringUtils.hasText(spot.getAddress())) {
                            detail.setAddress(spot.getAddress());
                        }
                        if (StringUtils.hasText(spot.getCoverImage())) {
                            detail.setImageUrl(spot.getCoverImage());
                        }
                    }
                }

                routeDetailMapper.insert(detail);
            }
        }

        if (request.getTransfers() != null) {
            for (SaveOfficialRouteFromAiRequest.OpenPlanTransferDTO transferDTO : request.getTransfers()) {
                if (transferDTO == null) {
                    continue;
                }
                RouteDetail detail = new RouteDetail();
                detail.setRouteId(route.getId());
                detail.setDayNo(0);
                detail.setSort(999);
                detail.setTitle(transferDTO.getFromName() + " -> " + transferDTO.getToName());
                detail.setDescription(transferDTO.getSummary());
                detail.setTransportMode(transferDTO.getRecommendedMode());
                detail.setTransportDistance(transferDTO.getDistance());
                detail.setTransportDuration(transferDTO.getDuration());
                detail.setTransportCost(transferDTO.getCost());
                detail.setTransportSummary(transferDTO.getSummary());
                routeDetailMapper.insert(detail);
            }
        }

        return route.getId();
    }
}
