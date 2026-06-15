package com.travel.guide.controller;

import com.travel.guide.common.Result;
import com.travel.guide.dto.TripPlanGenerateRequest;
import com.travel.guide.service.TripPlannerService;
import com.travel.guide.vo.TripPlanVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/trip-planner")
public class TripPlannerController {

    private final TripPlannerService tripPlannerService;

    public TripPlannerController(TripPlannerService tripPlannerService) {
        this.tripPlannerService = tripPlannerService;
    }

    @GetMapping("/options")
    public Result<Map<String, Object>> options() {
        return Result.success(tripPlannerService.options());
    }

    @PostMapping("/generate")
    public Result<TripPlanVO> generate(@Valid @RequestBody(required = false) TripPlanGenerateRequest request) {
        try {
            return Result.success(tripPlannerService.generate(request));
        } catch (IllegalArgumentException exception) {
            return Result.fail(400, exception.getMessage());
        }
    }
}
