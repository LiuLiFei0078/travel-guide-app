package com.travel.guide.service;

import com.travel.guide.dto.SaveUserRoutePlanRequest;
import com.travel.guide.vo.UserRoutePlanVO;

import java.util.List;

public interface UserRoutePlanService {

    Long saveFromAi(SaveUserRoutePlanRequest request);

    List<UserRoutePlanVO> getMyPlans(Long userId, Integer page, Integer size);

    UserRoutePlanVO getDetail(Long id, Long userId);

    void deletePlan(Long id, Long userId);
}