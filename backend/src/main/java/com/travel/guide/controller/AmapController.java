package com.travel.guide.controller;

import com.travel.guide.common.Result;
import com.travel.guide.dto.AmapRoutePlanRequest;
import com.travel.guide.service.AmapService;
import com.travel.guide.vo.AmapGeoVO;
import com.travel.guide.vo.AmapPoiVO;
import com.travel.guide.vo.AmapRouteVO;
import com.travel.guide.vo.AmapTipVO;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/amap")
public class AmapController {

    private final AmapService amapService;

    public AmapController(AmapService amapService) {
        this.amapService = amapService;
    }

    @GetMapping("/pois/search")
    public Result<List<AmapPoiVO>> searchPois(@RequestParam String keyword,
                                               @RequestParam(required = false) String city) {
        try {
            List<AmapPoiVO> pois = amapService.searchPois(keyword, city);
            return Result.success(pois);
        } catch (IllegalArgumentException ex) {
            return Result.fail(ex.getMessage());
        } catch (IllegalStateException ex) {
            return Result.fail(ex.getMessage());
        }
    }

    @GetMapping("/geocode")
    public Result<AmapGeoVO> geocode(@RequestParam String address,
                                     @RequestParam(required = false) String city) {
        try {
            AmapGeoVO geoVO = amapService.geocode(address, city);
            return Result.success(geoVO);
        } catch (IllegalArgumentException ex) {
            return Result.fail(ex.getMessage());
        } catch (IllegalStateException ex) {
            return Result.fail(ex.getMessage());
        }
    }

    @PostMapping("/route/plan")
    public Result<AmapRouteVO> planRoute(@RequestBody AmapRoutePlanRequest request) {
        try {
            AmapRouteVO routeVO = amapService.planRoute(request);
            return Result.success(routeVO);
        } catch (IllegalArgumentException ex) {
            return Result.fail(ex.getMessage());
        } catch (IllegalStateException ex) {
            return Result.fail(ex.getMessage());
        }
    }

    @GetMapping("/tips")
    public Result<List<AmapTipVO>> searchTips(@RequestParam String keyword,
                                               @RequestParam(required = false) String city) {
        try {
            List<AmapTipVO> tips = amapService.searchTips(keyword, city);
            return Result.success(tips);
        } catch (IllegalArgumentException ex) {
            return Result.fail(ex.getMessage());
        } catch (IllegalStateException ex) {
            return Result.fail(ex.getMessage());
        }
    }
}