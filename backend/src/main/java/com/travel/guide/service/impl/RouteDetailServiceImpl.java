package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.guide.entity.RouteDetail;
import com.travel.guide.mapper.RouteDetailMapper;
import com.travel.guide.service.RouteDetailService;
import org.springframework.stereotype.Service;

@Service
public class RouteDetailServiceImpl extends ServiceImpl<RouteDetailMapper, RouteDetail> implements RouteDetailService {
}
