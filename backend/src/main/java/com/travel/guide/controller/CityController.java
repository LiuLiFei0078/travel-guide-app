package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.common.Result;
import com.travel.guide.entity.City;
import com.travel.guide.service.CityService;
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
@RequestMapping("/api/cities")
public class CityController {

    private static final Logger log = LoggerFactory.getLogger(CityController.class);

    private final CityService cityService;

    public CityController(CityService cityService) {
        this.cityService = cityService;
    }

    @GetMapping
    public Result<Page<City>> pageCities(
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {

        LambdaQueryWrapper<City> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .like(StringUtils.hasText(keyword), City::getName, keyword)
                .eq(status != null, City::getStatus, status)
                .orderByAsc(City::getSort)
                .orderByDesc(City::getId);

        Page<City> result = cityService.page(new Page<>(page, size), queryWrapper);
        log.info("查询城市列表成功：page={}, size={}, keyword={}, status={}", page, size, keyword, status);
        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<City> getCity(@PathVariable Long id) {
        City city = cityService.getById(id);
        if (city == null) {
            return Result.fail("城市不存在");
        }
        log.info("查看城市详情：cityId={}", id);
        return Result.success(city);
    }

    @PostMapping
    public Result<City> createCity(@RequestBody City city) {
        if (city == null || !StringUtils.hasText(city.getName())) {
            return Result.fail("城市名称不能为空");
        }

        LambdaQueryWrapper<City> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(City::getName, city.getName()).last("LIMIT 1");
        City existingCity = cityService.getOne(wrapper);
        if (existingCity != null) {
            log.info("已存在同名城市：name={}, id={}", city.getName(), existingCity.getId());
            return Result.success(existingCity);
        }

        city.setId(null);
        if (city.getStatus() == null) {
            city.setStatus(1);
        }
        if (city.getSort() == null) {
            city.setSort(0);
        }

        cityService.save(city);
        return Result.success(city);
    }

    @PostMapping("/complete")
    public Result<City> completeCityInfo(@RequestBody City city) {
        try {
            return Result.success(cityService.completeCityInfoByAi(city));
        } catch (IllegalArgumentException exception) {
            return Result.fail(400, exception.getMessage());
        } catch (IllegalStateException exception) {
            return Result.fail(exception.getMessage());
        } catch (Exception exception) {
            log.warn("AI 生成城市简介失败：{}", exception.getMessage());
            return Result.fail("AI 生成城市简介失败，请稍后重试");
        }
    }

    @PutMapping("/{id}")
    public Result<City> updateCity(@PathVariable Long id, @RequestBody City city) {
        if (city == null) {
            return Result.fail("请求参数不能为空");
        }

        City existingCity = cityService.getById(id);
        if (existingCity == null) {
            return Result.fail("城市不存在");
        }

        city.setId(id);
        cityService.updateById(city);
        return Result.success(cityService.getById(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteCity(@PathVariable Long id) {
        City city = cityService.getById(id);
        if (city == null) {
            return Result.fail("城市不存在");
        }

        cityService.removeById(id);
        return Result.success();
    }
}
