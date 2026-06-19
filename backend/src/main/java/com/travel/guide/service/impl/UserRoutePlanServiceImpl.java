package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.guide.dto.SaveUserRoutePlanRequest;
import com.travel.guide.entity.ScenicSpot;
import com.travel.guide.entity.UserRoutePlan;
import com.travel.guide.entity.UserRoutePlanStop;
import com.travel.guide.entity.UserRoutePlanTransfer;
import com.travel.guide.mapper.UserRoutePlanMapper;
import com.travel.guide.mapper.UserRoutePlanStopMapper;
import com.travel.guide.mapper.UserRoutePlanTransferMapper;
import com.travel.guide.service.ScenicSpotService;
import com.travel.guide.service.UserRoutePlanService;
import com.travel.guide.vo.UserRoutePlanVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UserRoutePlanServiceImpl implements UserRoutePlanService {

    private static final Logger log = LoggerFactory.getLogger(UserRoutePlanServiceImpl.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserRoutePlanMapper planMapper;

    private final UserRoutePlanStopMapper stopMapper;

    private final UserRoutePlanTransferMapper transferMapper;

    private final ScenicSpotService scenicSpotService;

    public UserRoutePlanServiceImpl(UserRoutePlanMapper planMapper,
                                     UserRoutePlanStopMapper stopMapper,
                                     UserRoutePlanTransferMapper transferMapper,
                                     ScenicSpotService scenicSpotService) {
        this.planMapper = planMapper;
        this.stopMapper = stopMapper;
        this.transferMapper = transferMapper;
        this.scenicSpotService = scenicSpotService;
    }

    @Override
    @Transactional
    public Long saveFromAi(SaveUserRoutePlanRequest request) {
        if (request.getUserId() == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        String title = request.getTitle();
        if (!StringUtils.hasText(title)) {
            title = (request.getCityName() != null ? request.getCityName() : "未知城市")
                    + (request.getDays() != null ? request.getDays() : 0) + "天AI路线";
        }

        UserRoutePlan plan = new UserRoutePlan();
        plan.setUserId(request.getUserId());
        plan.setTitle(title);
        plan.setCityName(request.getCityName());
        plan.setDays(request.getDays());
        plan.setPreferences(request.getPreferences());
        plan.setPace(request.getPace());
        plan.setSource(StringUtils.hasText(request.getSource()) ? request.getSource() : "ai");
        plan.setStatus(1);
        plan.setSummary(request.getSummary());
        planMapper.insert(plan);

        log.info("保存用户AI路线：planId={}, userId={}, title={}", plan.getId(), request.getUserId(), title);

        // 获取城市名用于高德搜索
        String cityName = request.getCityName();

        Map<Integer, Long> stopOrderToId = new LinkedHashMap<>();
        if (!CollectionUtils.isEmpty(request.getAllStops())) {
            for (SaveUserRoutePlanRequest.OpenPlanStopDTO stopDTO : request.getAllStops()) {
                if (stopDTO == null || !StringUtils.hasText(stopDTO.getName())) {
                    continue;
                }
                UserRoutePlanStop stop = new UserRoutePlanStop();
                stop.setPlanId(plan.getId());
                stop.setDayNo(stopDTO.getDayNo());
                stop.setStopOrder(stopDTO.getStopOrder());
                stop.setAmapPoiId(stopDTO.getAmapPoiId());
                stop.setSpotId(stopDTO.getSpotId());
                stop.setName(stopDTO.getName());
                stop.setAddress(stopDTO.getAddress());
                stop.setLongitude(stopDTO.getLongitude());
                stop.setLatitude(stopDTO.getLatitude());
                stop.setImageUrl(stopDTO.getImageUrl());
                stop.setDescription(stopDTO.getDescription());
                stop.setStartTime(stopDTO.getStartTime());
                stop.setEndTime(stopDTO.getEndTime());
                stop.setStayMinutes(stopDTO.getStayMinutes());
                stop.setCheckinTip(stopDTO.getCheckinTip());

                // 如果有 spotId，尝试补全景点经纬度并同步到 user_route_plan_stop
                if (stopDTO.getSpotId() != null) {
                    ScenicSpot spot = scenicSpotService.getById(stopDTO.getSpotId());
                    if (spot != null) {
                        // 补全景点经纬度（如果缺失）
                        scenicSpotService.completeSpotGeoIfMissing(spot, cityName);

                        // 同步景点数据到 user_route_plan_stop
                        if (spot.getLongitude() != null && stop.getLongitude() == null) {
                            stop.setLongitude(String.valueOf(spot.getLongitude()));
                        }
                        if (spot.getLatitude() != null && stop.getLatitude() == null) {
                            stop.setLatitude(String.valueOf(spot.getLatitude()));
                        }
                        if (StringUtils.hasText(spot.getAmapPoiId()) && !StringUtils.hasText(stop.getAmapPoiId())) {
                            stop.setAmapPoiId(spot.getAmapPoiId());
                        }
                        if (StringUtils.hasText(spot.getAddress()) && !StringUtils.hasText(stop.getAddress())) {
                            stop.setAddress(spot.getAddress());
                        }
                        if (StringUtils.hasText(spot.getCoverImage()) && !StringUtils.hasText(stop.getImageUrl())) {
                            stop.setImageUrl(spot.getCoverImage());
                        }
                    }
                } else if (StringUtils.hasText(stopDTO.getName()) && StringUtils.hasText(cityName)) {
                    // 如果没有 spotId 但有景点名称，根据名称匹配 scenic_spot 并补全经纬度
                    ScenicSpot spot = scenicSpotService.findByCityNameAndName(cityName, stopDTO.getName());
                    if (spot != null) {
                        // 补全景点经纬度（如果缺失）
                        scenicSpotService.completeSpotGeoIfMissing(spot, cityName);

                        // 同步景点数据到 user_route_plan_stop
                        if (spot.getLongitude() != null) {
                            stop.setLongitude(String.valueOf(spot.getLongitude()));
                        }
                        if (spot.getLatitude() != null) {
                            stop.setLatitude(String.valueOf(spot.getLatitude()));
                        }
                        if (StringUtils.hasText(spot.getAmapPoiId())) {
                            stop.setAmapPoiId(spot.getAmapPoiId());
                        }
                        if (StringUtils.hasText(spot.getAddress())) {
                            stop.setAddress(spot.getAddress());
                        }
                        if (StringUtils.hasText(spot.getCoverImage())) {
                            stop.setImageUrl(spot.getCoverImage());
                        }
                    }
                }

                stopMapper.insert(stop);
                if (stopDTO.getStopOrder() != null) {
                    stopOrderToId.put(stopDTO.getStopOrder(), stop.getId());
                }
            }
        }

        if (!CollectionUtils.isEmpty(request.getTransfers())) {
            for (SaveUserRoutePlanRequest.OpenPlanTransferDTO transferDTO : request.getTransfers()) {
                if (transferDTO == null) {
                    continue;
                }
                UserRoutePlanTransfer transfer = new UserRoutePlanTransfer();
                transfer.setPlanId(plan.getId());
                transfer.setFromStopId(transferDTO.getFromStopOrder() != null
                        ? stopOrderToId.get(transferDTO.getFromStopOrder()) : null);
                transfer.setToStopId(transferDTO.getToStopOrder() != null
                        ? stopOrderToId.get(transferDTO.getToStopOrder()) : null);
                transfer.setFromStopOrder(transferDTO.getFromStopOrder());
                transfer.setToStopOrder(transferDTO.getToStopOrder());
                transfer.setFromName(transferDTO.getFromName());
                transfer.setToName(transferDTO.getToName());
                transfer.setMode(transferDTO.getRecommendedMode());
                transfer.setDistance(transferDTO.getDistance());
                transfer.setDuration(transferDTO.getDuration());
                transfer.setCost(transferDTO.getCost());
                transfer.setSummary(transferDTO.getSummary());
                if (!CollectionUtils.isEmpty(transferDTO.getSteps())) {
                    try {
                        transfer.setStepsJson(OBJECT_MAPPER.writeValueAsString(transferDTO.getSteps()));
                    } catch (JsonProcessingException ex) {
                        log.warn("保存交通步骤JSON失败：from={}, to={}", transferDTO.getFromName(), transferDTO.getToName());
                    }
                }
                transferMapper.insert(transfer);
            }
        }

        return plan.getId();
    }

    @Override
    public List<UserRoutePlanVO> getMyPlans(Long userId, Integer page, Integer size) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        int pageNum = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);

        LambdaQueryWrapper<UserRoutePlan> query = new LambdaQueryWrapper<>();
        query.eq(UserRoutePlan::getUserId, userId)
                .eq(UserRoutePlan::getStatus, 1)
                .orderByDesc(UserRoutePlan::getCreatedTime);

        Page<UserRoutePlan> pageResult = planMapper.selectPage(new Page<>(pageNum, pageSize), query);
        return pageResult.getRecords().stream()
                .map(this::toPlanVO)
                .collect(Collectors.toList());
    }

    @Override
    public UserRoutePlanVO getDetail(Long id, Long userId) {
        if (id == null) {
            throw new IllegalArgumentException("路线ID不能为空");
        }
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        UserRoutePlan plan = planMapper.selectById(id);
        if (plan == null || plan.getStatus() == null || plan.getStatus() != 1) {
            throw new IllegalArgumentException("路线不存在或已删除");
        }
        if (!plan.getUserId().equals(userId)) {
            throw new IllegalArgumentException("无权查看该路线");
        }

        UserRoutePlanVO vo = toPlanVO(plan);

        LambdaQueryWrapper<UserRoutePlanStop> stopQuery = new LambdaQueryWrapper<>();
        stopQuery.eq(UserRoutePlanStop::getPlanId, id)
                .orderByAsc(UserRoutePlanStop::getDayNo)
                .orderByAsc(UserRoutePlanStop::getStopOrder);
        List<UserRoutePlanStop> stops = stopMapper.selectList(stopQuery);

        List<UserRoutePlanVO.UserRoutePlanStopVO> stopVOs = stops.stream()
                .map(this::toStopVO)
                .collect(Collectors.toList());
        vo.setStops(stopVOs);

        LambdaQueryWrapper<UserRoutePlanTransfer> transferQuery = new LambdaQueryWrapper<>();
        transferQuery.eq(UserRoutePlanTransfer::getPlanId, id)
                .orderByAsc(UserRoutePlanTransfer::getFromStopOrder);
        List<UserRoutePlanTransfer> transfers = transferMapper.selectList(transferQuery);

        List<UserRoutePlanVO.UserRoutePlanTransferVO> transferVOs = transfers.stream()
                .map(this::toTransferVO)
                .collect(Collectors.toList());
        vo.setTransfers(transferVOs);

        vo.setDailyPlans(buildDailyPlans(stopVOs));

        return vo;
    }

    @Override
    public void deletePlan(Long id, Long userId) {
        if (id == null) {
            throw new IllegalArgumentException("路线ID不能为空");
        }
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        UserRoutePlan plan = planMapper.selectById(id);
        if (plan == null || plan.getStatus() == null || plan.getStatus() != 1) {
            throw new IllegalArgumentException("路线不存在或已删除");
        }
        if (!plan.getUserId().equals(userId)) {
            throw new IllegalArgumentException("无权删除该路线");
        }

        plan.setStatus(0);
        planMapper.updateById(plan);
        log.info("用户删除AI路线：planId={}, userId={}", id, userId);
    }

    private UserRoutePlanVO toPlanVO(UserRoutePlan plan) {
        UserRoutePlanVO vo = new UserRoutePlanVO();
        vo.setId(plan.getId());
        vo.setUserId(plan.getUserId());
        vo.setTitle(plan.getTitle());
        vo.setCityName(plan.getCityName());
        vo.setDays(plan.getDays());
        vo.setPreferences(plan.getPreferences());
        vo.setPace(plan.getPace());
        vo.setSource(plan.getSource());
        vo.setStatus(plan.getStatus());
        vo.setSummary(plan.getSummary());
        vo.setCoverImage(plan.getCoverImage());
        if (plan.getCreatedTime() != null) {
            vo.setCreatedTime(plan.getCreatedTime().format(TIME_FORMAT));
        }
        if (plan.getUpdatedTime() != null) {
            vo.setUpdatedTime(plan.getUpdatedTime().format(TIME_FORMAT));
        }
        return vo;
    }

    private UserRoutePlanVO.UserRoutePlanStopVO toStopVO(UserRoutePlanStop stop) {
        UserRoutePlanVO.UserRoutePlanStopVO vo = new UserRoutePlanVO.UserRoutePlanStopVO();
        vo.setId(stop.getId());
        vo.setDayNo(stop.getDayNo());
        vo.setStopOrder(stop.getStopOrder());
        vo.setAmapPoiId(stop.getAmapPoiId());
        vo.setSpotId(stop.getSpotId());
        vo.setName(stop.getName());
        vo.setAddress(stop.getAddress());
        vo.setLongitude(stop.getLongitude());
        vo.setLatitude(stop.getLatitude());
        vo.setImageUrl(stop.getImageUrl());
        vo.setDescription(stop.getDescription());
        vo.setStartTime(stop.getStartTime());
        vo.setEndTime(stop.getEndTime());
        vo.setStayMinutes(stop.getStayMinutes());
        vo.setCheckinTip(stop.getCheckinTip());
        return vo;
    }

    private UserRoutePlanVO.UserRoutePlanTransferVO toTransferVO(UserRoutePlanTransfer transfer) {
        UserRoutePlanVO.UserRoutePlanTransferVO vo = new UserRoutePlanVO.UserRoutePlanTransferVO();
        vo.setId(transfer.getId());
        vo.setFromStopOrder(transfer.getFromStopOrder());
        vo.setToStopOrder(transfer.getToStopOrder());
        vo.setFromName(transfer.getFromName());
        vo.setToName(transfer.getToName());
        vo.setMode(transfer.getMode());
        vo.setDistance(transfer.getDistance());
        vo.setDuration(transfer.getDuration());
        vo.setCost(transfer.getCost());
        vo.setSummary(transfer.getSummary());
        if (StringUtils.hasText(transfer.getStepsJson())) {
            try {
                @SuppressWarnings("unchecked")
                List<String> steps = OBJECT_MAPPER.readValue(transfer.getStepsJson(), List.class);
                vo.setSteps(steps);
            } catch (Exception ex) {
                log.warn("解析交通步骤JSON失败：transferId={}", transfer.getId());
            }
        }
        return vo;
    }

    private List<UserRoutePlanVO.DailyGroupVO> buildDailyPlans(List<UserRoutePlanVO.UserRoutePlanStopVO> stops) {
        Map<Integer, List<UserRoutePlanVO.UserRoutePlanStopVO>> grouped = new LinkedHashMap<>();
        for (UserRoutePlanVO.UserRoutePlanStopVO stop : stops) {
            int dayNo = stop.getDayNo() != null ? stop.getDayNo() : 1;
            grouped.computeIfAbsent(dayNo, k -> new ArrayList<>()).add(stop);
        }

        List<UserRoutePlanVO.DailyGroupVO> result = new ArrayList<>();
        for (Map.Entry<Integer, List<UserRoutePlanVO.UserRoutePlanStopVO>> entry : grouped.entrySet()) {
            UserRoutePlanVO.DailyGroupVO dg = new UserRoutePlanVO.DailyGroupVO();
            dg.setDayNo(entry.getKey());
            dg.setTitle("第 " + entry.getKey() + " 天");
            dg.setSummary("共 " + entry.getValue().size() + " 个站点");
            dg.setStops(entry.getValue());
            result.add(dg);
        }
        return result;
    }
}