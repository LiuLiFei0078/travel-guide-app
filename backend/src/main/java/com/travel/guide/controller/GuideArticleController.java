package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.common.Result;
import com.travel.guide.dto.GuideArticleGenerateRequest;
import com.travel.guide.entity.GuideArticle;
import com.travel.guide.service.GuideArticleService;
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
@RequestMapping("/api/guides")
public class GuideArticleController {

    private static final Logger log = LoggerFactory.getLogger(GuideArticleController.class);

    private final GuideArticleService guideArticleService;

    public GuideArticleController(GuideArticleService guideArticleService) {
        this.guideArticleService = guideArticleService;
    }

    @GetMapping
    public Result<Page<GuideArticle>> pageGuideArticles(
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {

        LambdaQueryWrapper<GuideArticle> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(cityId != null, GuideArticle::getCityId, cityId)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(GuideArticle::getTitle, keyword)
                        .or()
                        .like(GuideArticle::getSummary, keyword)
                        .or()
                        .like(GuideArticle::getTags, keyword))
                .eq(status != null, GuideArticle::getStatus, status)
                .orderByAsc(GuideArticle::getSort)
                .orderByDesc(GuideArticle::getId);

        Page<GuideArticle> result = guideArticleService.page(new Page<>(page, size), queryWrapper);
        log.info("查询攻略列表成功：page={}, size={}, cityId={}, keyword={}, status={}", page, size, cityId, keyword, status);
        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<GuideArticle> getGuideArticle(@PathVariable Long id) {
        GuideArticle guideArticle = guideArticleService.getById(id);
        if (guideArticle == null) {
            return Result.fail("攻略不存在");
        }

        LambdaUpdateWrapper<GuideArticle> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper
                .eq(GuideArticle::getId, id)
                .setSql("view_count = COALESCE(view_count, 0) + 1");
        guideArticleService.update(updateWrapper);

        log.info("查看攻略详情：guideId={}", id);
        return Result.success(guideArticleService.getById(id));
    }

    @PostMapping
    public Result<GuideArticle> createGuideArticle(@RequestBody GuideArticle guideArticle) {
        if (guideArticle == null) {
            return Result.fail("请求参数不能为空");
        }
        if (!StringUtils.hasText(guideArticle.getTitle())) {
            return Result.fail("攻略标题不能为空");
        }

        guideArticle.setId(null);
        if (guideArticle.getViewCount() == null) {
            guideArticle.setViewCount(0);
        }
        if (guideArticle.getStatus() == null) {
            guideArticle.setStatus(1);
        }
        if (guideArticle.getSort() == null) {
            guideArticle.setSort(0);
        }

        guideArticleService.save(guideArticle);
        return Result.success(guideArticle);
    }

    @PostMapping("/generate")
    public Result<GuideArticle> generateGuideArticle(@RequestBody GuideArticleGenerateRequest request) {
        try {
            GuideArticle guideArticle = new GuideArticle();
            if (request != null) {
                guideArticle.setCityId(request.getCityId());
                guideArticle.setTitle(request.getTitle());
                guideArticle.setSummary(request.getSummary());
                guideArticle.setContent(request.getContent());
                guideArticle.setTags(request.getTags());
            }
            return Result.success(guideArticleService.generateGuideArticleByAi(
                    guideArticle,
                    request == null ? null : request.getCityName()));
        } catch (IllegalArgumentException exception) {
            return Result.fail(400, exception.getMessage());
        } catch (IllegalStateException exception) {
            return Result.fail(exception.getMessage());
        } catch (Exception exception) {
            log.warn("AI 生成攻略失败：{}", exception.getMessage());
            return Result.fail("AI 生成攻略失败，请稍后重试");
        }
    }

    @PutMapping("/{id}")
    public Result<GuideArticle> updateGuideArticle(@PathVariable Long id, @RequestBody GuideArticle guideArticle) {
        if (guideArticle == null) {
            return Result.fail("请求参数不能为空");
        }

        GuideArticle existingGuideArticle = guideArticleService.getById(id);
        if (existingGuideArticle == null) {
            return Result.fail("攻略不存在");
        }

        guideArticle.setId(id);
        guideArticleService.updateById(guideArticle);
        return Result.success(guideArticleService.getById(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteGuideArticle(@PathVariable Long id) {
        GuideArticle guideArticle = guideArticleService.getById(id);
        if (guideArticle == null) {
            return Result.fail("攻略不存在");
        }

        guideArticleService.removeById(id);
        return Result.success();
    }
}
