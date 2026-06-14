package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.common.Result;
import com.travel.guide.entity.Banner;
import com.travel.guide.service.BannerService;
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
@RequestMapping("/api/banners")
public class BannerController {

    private final BannerService bannerService;

    public BannerController(BannerService bannerService) {
        this.bannerService = bannerService;
    }

    @GetMapping
    public Result<Page<Banner>> pageBanners(
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Integer status) {

        LambdaQueryWrapper<Banner> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(status != null, Banner::getStatus, status)
                .orderByAsc(Banner::getSort)
                .orderByDesc(Banner::getId);

        return Result.success(bannerService.page(new Page<>(page, size), queryWrapper));
    }

    @GetMapping("/{id}")
    public Result<Banner> getBanner(@PathVariable Long id) {
        Banner banner = bannerService.getById(id);
        if (banner == null) {
            return Result.fail("轮播图不存在");
        }
        return Result.success(banner);
    }

    @PostMapping
    public Result<Banner> createBanner(@RequestBody Banner banner) {
        if (banner == null) {
            return Result.fail("请求参数不能为空");
        }
        if (!StringUtils.hasText(banner.getImageUrl())) {
            return Result.fail("轮播图图片不能为空");
        }

        banner.setId(null);
        if (banner.getStatus() == null) {
            banner.setStatus(1);
        }
        if (banner.getSort() == null) {
            banner.setSort(0);
        }

        bannerService.save(banner);
        return Result.success(banner);
    }

    @PutMapping("/{id}")
    public Result<Banner> updateBanner(@PathVariable Long id, @RequestBody Banner banner) {
        if (banner == null) {
            return Result.fail("请求参数不能为空");
        }

        Banner existingBanner = bannerService.getById(id);
        if (existingBanner == null) {
            return Result.fail("轮播图不存在");
        }

        banner.setId(id);
        bannerService.updateById(banner);
        return Result.success(bannerService.getById(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteBanner(@PathVariable Long id) {
        Banner banner = bannerService.getById(id);
        if (banner == null) {
            return Result.fail("轮播图不存在");
        }

        bannerService.removeById(id);
        return Result.success();
    }
}
