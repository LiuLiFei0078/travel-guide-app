package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.common.Result;
import com.travel.guide.dto.SaveOfficialRouteFromAiRequest;
import com.travel.guide.entity.RouteDetail;
import com.travel.guide.entity.TravelRoute;
import com.travel.guide.service.RouteDetailService;
import com.travel.guide.service.TravelRouteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/routes")
public class TravelRouteController {

    private static final Logger log = LoggerFactory.getLogger(TravelRouteController.class);

    private final TravelRouteService travelRouteService;

    private final RouteDetailService routeDetailService;

    public TravelRouteController(TravelRouteService travelRouteService, RouteDetailService routeDetailService) {
        this.travelRouteService = travelRouteService;
        this.routeDetailService = routeDetailService;
    }

    @GetMapping
    public Result<Page<TravelRoute>> pageTravelRoutes(
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer days) {

        LambdaQueryWrapper<TravelRoute> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(cityId != null, TravelRoute::getCityId, cityId)
                .eq(days != null, TravelRoute::getDays, days)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(TravelRoute::getTitle, keyword)
                        .or()
                        .like(TravelRoute::getSummary, keyword))
                .eq(status != null, TravelRoute::getStatus, status)
                .orderByAsc(TravelRoute::getSort)
                .orderByDesc(TravelRoute::getId);

        Page<TravelRoute> result = travelRouteService.page(new Page<>(page, size), queryWrapper);
        log.info("查询路线列表成功：page={}, size={}, cityId={}, keyword={}, status={}, days={}",
                page, size, cityId, keyword, status, days);
        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> getTravelRoute(@PathVariable Long id) {
        TravelRoute travelRoute = travelRouteService.getById(id);
        if (travelRoute == null) {
            return Result.fail("路线不存在");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("route", travelRoute);
        result.put("details", listRouteDetails(id));
        log.info("查看路线详情：routeId={}", id);
        return Result.success(result);
    }

    @PostMapping
    public Result<TravelRoute> createTravelRoute(@RequestBody TravelRoute travelRoute) {
        if (travelRoute == null) {
            return Result.fail("请求参数不能为空");
        }
        if (!StringUtils.hasText(travelRoute.getTitle())) {
            return Result.fail("路线标题不能为空");
        }
        if (travelRoute.getCityId() == null) {
            return Result.fail("城市ID不能为空");
        }

        travelRoute.setId(null);
        if (travelRoute.getDays() == null) {
            travelRoute.setDays(1);
        }
        if (travelRoute.getStatus() == null) {
            travelRoute.setStatus(1);
        }
        if (travelRoute.getSort() == null) {
            travelRoute.setSort(0);
        }

        travelRouteService.save(travelRoute);
        return Result.success(travelRoute);
    }

    @PutMapping("/{id}")
    public Result<TravelRoute> updateTravelRoute(@PathVariable Long id, @RequestBody TravelRoute travelRoute) {
        if (travelRoute == null) {
            return Result.fail("请求参数不能为空");
        }

        TravelRoute existingTravelRoute = travelRouteService.getById(id);
        if (existingTravelRoute == null) {
            return Result.fail("路线不存在");
        }

        travelRoute.setId(id);
        travelRouteService.updateById(travelRoute);
        return Result.success(travelRouteService.getById(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTravelRoute(@PathVariable Long id) {
        TravelRoute travelRoute = travelRouteService.getById(id);
        if (travelRoute == null) {
            return Result.fail("路线不存在");
        }

        routeDetailService.remove(new LambdaQueryWrapper<RouteDetail>().eq(RouteDetail::getRouteId, id));
        travelRouteService.removeById(id);
        return Result.success();
    }

    @GetMapping("/{id}/details")
    public Result<List<RouteDetail>> listTravelRouteDetails(@PathVariable Long id) {
        TravelRoute travelRoute = travelRouteService.getById(id);
        if (travelRoute == null) {
            return Result.fail("路线不存在");
        }

        return Result.success(listRouteDetails(id));
    }

    @PostMapping("/{id}/details")
    public Result<RouteDetail> createTravelRouteDetail(@PathVariable Long id, @RequestBody RouteDetail routeDetail) {
        TravelRoute travelRoute = travelRouteService.getById(id);
        if (travelRoute == null) {
            return Result.fail("路线不存在");
        }
        if (routeDetail == null) {
            return Result.fail("请求参数不能为空");
        }

        routeDetail.setId(null);
        routeDetail.setRouteId(id);
        if (routeDetail.getDayNo() == null) {
            routeDetail.setDayNo(1);
        }
        if (routeDetail.getSort() == null) {
            routeDetail.setSort(0);
        }

        routeDetailService.save(routeDetail);
        return Result.success(routeDetail);
    }

    @PutMapping("/details/{detailId}")
    public Result<RouteDetail> updateTravelRouteDetail(@PathVariable Long detailId,
                                                       @RequestBody RouteDetail routeDetail) {
        if (routeDetail == null) {
            return Result.fail("请求参数不能为空");
        }

        RouteDetail existingRouteDetail = routeDetailService.getById(detailId);
        if (existingRouteDetail == null) {
            return Result.fail("路线明细不存在");
        }

        routeDetail.setId(detailId);
        routeDetail.setRouteId(existingRouteDetail.getRouteId());
        routeDetailService.updateById(routeDetail);
        return Result.success(routeDetailService.getById(detailId));
    }

    @DeleteMapping("/details/{detailId}")
    public Result<Void> deleteTravelRouteDetail(@PathVariable Long detailId) {
        RouteDetail routeDetail = routeDetailService.getById(detailId);
        if (routeDetail == null) {
            return Result.fail("路线明细不存在");
        }

        routeDetailService.removeById(detailId);
        return Result.success();
    }

    @PostMapping("/save-from-ai")
    public Result<Map<String, Long>> saveOfficialRouteFromAi(@RequestBody SaveOfficialRouteFromAiRequest request) {
        try {
            Long routeId = travelRouteService.saveOfficialRouteFromAi(request);
            Map<String, Long> data = new LinkedHashMap<>();
            data.put("routeId", routeId);
            return Result.success(data);
        } catch (IllegalArgumentException ex) {
            log.warn("保存AI官方路线参数错误：{}", ex.getMessage());
            return Result.fail(ex.getMessage());
        } catch (Exception ex) {
            log.error("保存AI官方路线失败", ex);
            return Result.fail("保存AI官方路线失败：" + ex.getMessage());
        }
    }

    private List<RouteDetail> listRouteDetails(Long routeId) {
        LambdaQueryWrapper<RouteDetail> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(RouteDetail::getRouteId, routeId)
                .orderByAsc(RouteDetail::getDayNo)
                .orderByAsc(RouteDetail::getSort)
                .orderByAsc(RouteDetail::getId);
        return routeDetailService.list(queryWrapper);
    }
}
