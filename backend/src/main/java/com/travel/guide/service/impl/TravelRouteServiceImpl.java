package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.guide.entity.TravelRoute;
import com.travel.guide.mapper.TravelRouteMapper;
import com.travel.guide.service.TravelRouteService;
import org.springframework.stereotype.Service;

@Service
public class TravelRouteServiceImpl extends ServiceImpl<TravelRouteMapper, TravelRoute> implements TravelRouteService {
}
