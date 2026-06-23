package com.travel.guide.controller;

import com.travel.guide.common.Result;
import com.travel.guide.entity.UserBehavior;
import com.travel.guide.service.UserBehaviorService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/user-behaviors")
public class UserBehaviorController {

    private final UserBehaviorService userBehaviorService;

    public UserBehaviorController(UserBehaviorService userBehaviorService) {
        this.userBehaviorService = userBehaviorService;
    }

    @PostMapping
    public Result<UserBehavior> recordBehavior(@RequestBody UserBehavior userBehavior) {
        if (userBehavior == null || userBehavior.getUserId() == null) {
            return Result.fail("用户ID不能为空");
        }
        if (!StringUtils.hasText(userBehavior.getBehaviorType())) {
            return Result.fail("行为类型不能为空");
        }
        if (!StringUtils.hasText(userBehavior.getTargetType())) {
            return Result.fail("目标类型不能为空");
        }

        return Result.success(userBehaviorService.recordBehavior(userBehavior));
    }

    @GetMapping("/profile")
    public Result<Map<String, Object>> getUserInterestProfile(@RequestParam(required = false) Long userId) {
        if (userId == null) {
            return Result.fail("用户ID不能为空");
        }
        return Result.success(userBehaviorService.getUserInterestProfile(userId));
    }
}
