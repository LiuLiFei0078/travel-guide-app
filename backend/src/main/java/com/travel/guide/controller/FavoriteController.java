package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.common.Result;
import com.travel.guide.entity.Favorite;
import com.travel.guide.service.FavoriteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private static final Logger log = LoggerFactory.getLogger(FavoriteController.class);

    private static final Set<String> ALLOWED_TARGET_TYPES = Set.of("spot", "guide", "route");

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public Result<Page<Favorite>> pageFavorites(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String targetType,
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size) {

        if (userId == null) {
            return Result.fail("用户ID不能为空");
        }
        if (StringUtils.hasText(targetType) && !isValidTargetType(targetType)) {
            return Result.fail("收藏类型不正确");
        }

        LambdaQueryWrapper<Favorite> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(Favorite::getUserId, userId)
                .eq(StringUtils.hasText(targetType), Favorite::getTargetType, normalizeTargetType(targetType))
                .orderByDesc(Favorite::getId);

        return Result.success(favoriteService.page(new Page<>(page, size), queryWrapper));
    }

    @PostMapping
    public Result<Favorite> createFavorite(@RequestBody Favorite favorite) {
        Result<Void> validationResult = validateFavoriteParams(
                favorite == null ? null : favorite.getUserId(),
                favorite == null ? null : favorite.getTargetId(),
                favorite == null ? null : favorite.getTargetType());
        if (validationResult != null) {
            return Result.fail(validationResult.getMessage());
        }

        String targetType = normalizeTargetType(favorite.getTargetType());
        Favorite existingFavorite = getFavorite(favorite.getUserId(), favorite.getTargetId(), targetType);
        if (existingFavorite != null) {
            log.info("重复收藏，返回已有记录：userId={}, targetType={}, targetId={}", favorite.getUserId(), targetType, favorite.getTargetId());
            return Result.success(existingFavorite);
        }

        favorite.setId(null);
        favorite.setTargetType(targetType);
        try {
            favoriteService.save(favorite);
            log.info("新增收藏成功：userId={}, targetType={}, targetId={}", favorite.getUserId(), targetType, favorite.getTargetId());
            return Result.success(favorite);
        } catch (DuplicateKeyException exception) {
            existingFavorite = getFavorite(favorite.getUserId(), favorite.getTargetId(), targetType);
            if (existingFavorite != null) {
                log.info("重复收藏，返回已有记录：userId={}, targetType={}, targetId={}", favorite.getUserId(), targetType, favorite.getTargetId());
                return Result.success(existingFavorite);
            }
            log.warn("新增收藏失败：userId={}, targetType={}, targetId={}, 原因=唯一索引冲突后未找到已有记录",
                    favorite.getUserId(), targetType, favorite.getTargetId());
            return Result.fail("收藏失败，请稍后重试");
        }
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteFavorite(@PathVariable Long id) {
        Favorite favorite = favoriteService.getById(id);
        if (favorite == null) {
            return Result.fail("收藏不存在");
        }

        favoriteService.removeById(id);
        log.info("根据收藏ID删除成功：favoriteId={}, userId={}, targetType={}, targetId={}",
                id, favorite.getUserId(), favorite.getTargetType(), favorite.getTargetId());
        return Result.success();
    }

    @DeleteMapping
    public Result<Void> cancelFavorite(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long targetId,
            @RequestParam(required = false) String targetType) {

        Result<Void> validationResult = validateFavoriteParams(userId, targetId, targetType);
        if (validationResult != null) {
            return Result.fail(validationResult.getMessage());
        }

        Favorite favorite = getFavorite(userId, targetId, normalizeTargetType(targetType));
        if (favorite == null) {
            return Result.fail("收藏不存在");
        }

        favoriteService.removeById(favorite.getId());
        log.info("取消收藏成功：userId={}, targetType={}, targetId={}", userId, normalizeTargetType(targetType), targetId);
        return Result.success();
    }

    @GetMapping("/check")
    public Result<Boolean> checkFavorite(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long targetId,
            @RequestParam(required = false) String targetType) {

        Result<Void> validationResult = validateFavoriteParams(userId, targetId, targetType);
        if (validationResult != null) {
            return Result.fail(validationResult.getMessage());
        }

        Favorite favorite = getFavorite(userId, targetId, normalizeTargetType(targetType));
        return Result.success(favorite != null);
    }

    private Result<Void> validateFavoriteParams(Long userId, Long targetId, String targetType) {
        if (userId == null) {
            return Result.fail("用户ID不能为空");
        }
        if (targetId == null) {
            return Result.fail("收藏目标ID不能为空");
        }
        if (!StringUtils.hasText(targetType)) {
            return Result.fail("收藏类型不能为空");
        }
        if (!isValidTargetType(targetType)) {
            return Result.fail("收藏类型不正确");
        }
        return null;
    }

    private Favorite getFavorite(Long userId, Long targetId, String targetType) {
        LambdaQueryWrapper<Favorite> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getTargetId, targetId)
                .eq(Favorite::getTargetType, targetType);
        return favoriteService.getOne(queryWrapper, false);
    }

    private boolean isValidTargetType(String targetType) {
        return ALLOWED_TARGET_TYPES.contains(normalizeTargetType(targetType));
    }

    private String normalizeTargetType(String targetType) {
        return targetType == null ? null : targetType.trim();
    }
}
