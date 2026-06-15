package com.travel.guide.service;

import com.travel.guide.dto.TripPlanGenerateRequest;
import com.travel.guide.vo.TripPlanVO;

import java.util.Map;

public interface TripPlannerService {

    TripPlanVO generate(TripPlanGenerateRequest request);

    Map<String, Object> options();
}
