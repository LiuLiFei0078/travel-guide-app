package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.common.Result;
import com.travel.guide.entity.City;
import com.travel.guide.entity.ScenicSpot;
import com.travel.guide.service.CityService;
import com.travel.guide.service.ScenicSpotService;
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

@RestController
@RequestMapping("/api/spots")
public class ScenicSpotController {

    private static final Logger log = LoggerFactory.getLogger(ScenicSpotController.class);

    private final ScenicSpotService scenicSpotService;
    private final CityService cityService;

    public ScenicSpotController(ScenicSpotService scenicSpotService, CityService cityService) {
        this.scenicSpotService = scenicSpotService;
        this.cityService = cityService;
    }

    @GetMapping
    public Result<Page<ScenicSpot>> pageScenicSpots(
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {

        LambdaQueryWrapper<ScenicSpot> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(cityId != null, ScenicSpot::getCityId, cityId)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(ScenicSpot::getName, keyword)
                        .or()
                        .like(ScenicSpot::getAddress, keyword))
                .eq(status != null, ScenicSpot::getStatus, status)
                .orderByAsc(ScenicSpot::getSort)
                .orderByDesc(ScenicSpot::getId);

        Page<ScenicSpot> result = scenicSpotService.page(new Page<>(page, size), queryWrapper);
        log.info("查询景点列表成功：page={}, size={}, cityId={}, keyword={}, status={}", page, size, cityId, keyword, status);
        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<ScenicSpot> getScenicSpot(@PathVariable Long id) {
        ScenicSpot scenicSpot = scenicSpotService.getById(id);
        if (scenicSpot == null) {
            return Result.fail("景点不存在");
        }
        log.info("查看景点详情：spotId={}", id);
        return Result.success(scenicSpot);
    }

    @PostMapping
    public Result<ScenicSpot> createScenicSpot(@RequestBody ScenicSpot scenicSpot) {
        if (scenicSpot == null) {
            return Result.fail("请求参数不能为空");
        }
        if (scenicSpot.getCityId() == null) {
            return Result.fail("城市ID不能为空");
        }
        if (!StringUtils.hasText(scenicSpot.getName())) {
            return Result.fail("景点名称不能为空");
        }

        scenicSpot.setId(null);
        if (scenicSpot.getStatus() == null) {
            scenicSpot.setStatus(1);
        }
        if (scenicSpot.getSort() == null) {
            scenicSpot.setSort(0);
        }

        scenicSpotService.save(scenicSpot);

        // 兜底：如果有空字段，尝试通过高德和 AI 自动补全
        completeSpotInfoIfNeeded(scenicSpot);

        return Result.success(scenicSpot);
    }

    @PutMapping("/{id}")
    public Result<ScenicSpot> updateScenicSpot(@PathVariable Long id, @RequestBody ScenicSpot scenicSpot) {
        if (scenicSpot == null) {
            return Result.fail("请求参数不能为空");
        }

        ScenicSpot existingScenicSpot = scenicSpotService.getById(id);
        if (existingScenicSpot == null) {
            return Result.fail("景点不存在");
        }

        scenicSpot.setId(id);
        scenicSpotService.updateById(scenicSpot);

        // 兜底：如果有空字段，尝试通过高德和 AI 自动补全
        ScenicSpot updated = scenicSpotService.getById(id);
        if (updated != null) {
            completeSpotInfoIfNeeded(updated);
        }

        return Result.success(scenicSpotService.getById(id));
    }

    @PostMapping("/complete")
    public Result<ScenicSpot> completeSpotInfo(@RequestBody ScenicSpot scenicSpot) {
        if (scenicSpot == null) {
            return Result.fail("请求参数不能为空");
        }
        if (!StringUtils.hasText(scenicSpot.getName())) {
            return Result.fail("景点名称不能为空");
        }
        if (scenicSpot.getCityId() == null) {
            return Result.fail("城市ID不能为空");
        }

        City city = cityService.getById(scenicSpot.getCityId());
        if (city == null) {
            return Result.fail("城市不存在");
        }

        log.info("AI 补全景点信息：name={}, cityId={}, city={}",
                scenicSpot.getName(), scenicSpot.getCityId(), city.getName());

        scenicSpotService.completeSpotInfoIfMissing(scenicSpot, city.getName());

        return Result.success(scenicSpot);
    }

    private void completeSpotInfoIfNeeded(ScenicSpot scenicSpot) {
        if (scenicSpot == null || scenicSpot.getId() == null) {
            return;
        }
        if (!StringUtils.hasText(scenicSpot.getName()) || scenicSpot.getCityId() == null) {
            return;
        }

        City city = cityService.getById(scenicSpot.getCityId());
        if (city == null || !StringUtils.hasText(city.getName())) {
            return;
        }

        log.info("景点有空字段，尝试高德和 AI 自动补全：spotId={}, name={}, city={}",
                scenicSpot.getId(), scenicSpot.getName(), city.getName());
        scenicSpotService.completeSpotInfoIfMissing(scenicSpot, city.getName());
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteScenicSpot(@PathVariable Long id) {
        ScenicSpot scenicSpot = scenicSpotService.getById(id);
        if (scenicSpot == null) {
            return Result.fail("景点不存在");
        }

        scenicSpotService.removeById(id);
        return Result.success();
    }
}
