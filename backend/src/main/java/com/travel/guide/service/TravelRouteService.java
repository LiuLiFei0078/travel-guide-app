package com.travel.guide.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.guide.dto.SaveOfficialRouteFromAiRequest;
import com.travel.guide.entity.TravelRoute;

public interface TravelRouteService extends IService<TravelRoute> {

    Long saveOfficialRouteFromAi(SaveOfficialRouteFromAiRequest request);
}
