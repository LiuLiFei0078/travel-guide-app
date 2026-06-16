package com.travel.guide.service;

import com.travel.guide.dto.AmapRoutePlanRequest;
import com.travel.guide.vo.AmapGeoVO;
import com.travel.guide.vo.AmapPoiVO;
import com.travel.guide.vo.AmapRouteVO;

import java.util.List;

public interface AmapService {

    List<AmapPoiVO> searchPois(String keyword, String city);

    AmapGeoVO geocode(String address, String city);

    AmapRouteVO planRoute(AmapRoutePlanRequest request);
}