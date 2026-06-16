package com.travel.guide.controller;

import com.travel.guide.common.Result;
import com.travel.guide.dto.OpenTripPlanRequest;
import com.travel.guide.service.OpenTripPlannerService;
import com.travel.guide.vo.OpenTripPlanVO;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai-trip-planner")
public class AiTripPlannerController {

    private final OpenTripPlannerService openTripPlannerService;

    public AiTripPlannerController(OpenTripPlannerService openTripPlannerService) {
        this.openTripPlannerService = openTripPlannerService;
    }

    @PostMapping("/generate-open")
    public Result<OpenTripPlanVO> generateOpen(@RequestBody OpenTripPlanRequest request) {
        try {
            OpenTripPlanVO plan = openTripPlannerService.generate(request);
            return Result.success(plan);
        } catch (IllegalArgumentException ex) {
            return Result.fail(ex.getMessage());
        } catch (Exception ex) {
            return Result.fail("开放式 AI 路线规划失败：" + ex.getMessage());
        }
    }
}