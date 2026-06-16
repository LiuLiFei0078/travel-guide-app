package com.travel.guide.service;

import com.travel.guide.dto.OpenTripPlanRequest;
import com.travel.guide.vo.OpenTripPlanVO;

public interface OpenTripPlannerService {

    OpenTripPlanVO generate(OpenTripPlanRequest request);
}