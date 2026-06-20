package com.travel.guide.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.guide.entity.City;

public interface CityService extends IService<City> {

    City completeCityInfoByAi(City city);
}
