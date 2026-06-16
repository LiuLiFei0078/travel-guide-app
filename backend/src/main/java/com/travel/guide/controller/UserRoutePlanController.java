package com.travel.guide.controller;

import com.travel.guide.common.Result;
import com.travel.guide.dto.SaveUserRoutePlanRequest;
import com.travel.guide.service.UserRoutePlanService;
import com.travel.guide.vo.UserRoutePlanVO;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user-route-plans")
public class UserRoutePlanController {

    private final UserRoutePlanService userRoutePlanService;

    public UserRoutePlanController(UserRoutePlanService userRoutePlanService) {
        this.userRoutePlanService = userRoutePlanService;
    }

    @PostMapping("/save-from-ai")
    public Result<Map<String, Long>> saveFromAi(@RequestBody SaveUserRoutePlanRequest request) {
        try {
            Long planId = userRoutePlanService.saveFromAi(request);
            Map<String, Long> data = new LinkedHashMap<>();
            data.put("planId", planId);
            return Result.success(data);
        } catch (IllegalArgumentException ex) {
            return Result.fail(ex.getMessage());
        } catch (Exception ex) {
            return Result.fail("保存AI路线失败：" + ex.getMessage());
        }
    }

    @GetMapping("/my")
    public Result<List<UserRoutePlanVO>> getMyPlans(@RequestParam Long userId,
                                                     @RequestParam(required = false, defaultValue = "1") Integer page,
                                                     @RequestParam(required = false, defaultValue = "10") Integer size) {
        try {
            List<UserRoutePlanVO> plans = userRoutePlanService.getMyPlans(userId, page, size);
            return Result.success(plans);
        } catch (IllegalArgumentException ex) {
            return Result.fail(ex.getMessage());
        } catch (Exception ex) {
            return Result.fail("查询我的路线失败：" + ex.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<UserRoutePlanVO> getDetail(@PathVariable Long id,
                                              @RequestParam Long userId) {
        try {
            UserRoutePlanVO detail = userRoutePlanService.getDetail(id, userId);
            return Result.success(detail);
        } catch (IllegalArgumentException ex) {
            return Result.fail(ex.getMessage());
        } catch (Exception ex) {
            return Result.fail("查询路线详情失败：" + ex.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result<String> deletePlan(@PathVariable Long id,
                                      @RequestParam Long userId) {
        try {
            userRoutePlanService.deletePlan(id, userId);
            return Result.success("删除成功");
        } catch (IllegalArgumentException ex) {
            return Result.fail(ex.getMessage());
        } catch (Exception ex) {
            return Result.fail("删除路线失败：" + ex.getMessage());
        }
    }
}