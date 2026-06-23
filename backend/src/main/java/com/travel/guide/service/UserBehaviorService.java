package com.travel.guide.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.guide.entity.UserBehavior;

import java.util.Map;

public interface UserBehaviorService extends IService<UserBehavior> {

    UserBehavior recordBehavior(UserBehavior userBehavior);

    Map<String, Object> getUserInterestProfile(Long userId);
}
