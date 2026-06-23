package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.guide.entity.UserBehavior;
import com.travel.guide.mapper.UserBehaviorMapper;
import com.travel.guide.service.UserBehaviorService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserBehaviorServiceImpl extends ServiceImpl<UserBehaviorMapper, UserBehavior> implements UserBehaviorService {

    @Override
    public UserBehavior recordBehavior(UserBehavior userBehavior) {
        userBehavior.setId(null);
        userBehavior.setBehaviorType(normalize(userBehavior.getBehaviorType()));
        userBehavior.setTargetType(normalize(userBehavior.getTargetType()));
        if (userBehavior.getScore() == null) {
            userBehavior.setScore(defaultScore(userBehavior.getBehaviorType()));
        }
        save(userBehavior);
        return userBehavior;
    }

    @Override
    public Map<String, Object> getUserInterestProfile(Long userId) {
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("cityScores", cityScores(userId));
        profile.put("keywordScores", keywordScores(userId));
        profile.put("typeScores", typeScores(userId));
        return profile;
    }

    private List<Map<String, Object>> cityScores(Long userId) {
        QueryWrapper<UserBehavior> queryWrapper = new QueryWrapper<>();
        queryWrapper
                .select("city_id AS cityId", "SUM(score) AS score")
                .eq("user_id", userId)
                .isNotNull("city_id")
                .groupBy("city_id")
                .orderByDesc("score")
                .last("LIMIT 5");
        return listMaps(queryWrapper);
    }

    private List<Map<String, Object>> keywordScores(Long userId) {
        QueryWrapper<UserBehavior> queryWrapper = new QueryWrapper<>();
        queryWrapper
                .select("keyword", "SUM(score) AS score")
                .eq("user_id", userId)
                .isNotNull("keyword")
                .ne("keyword", "")
                .groupBy("keyword")
                .orderByDesc("score")
                .last("LIMIT 10");
        return listMaps(queryWrapper);
    }

    private List<Map<String, Object>> typeScores(Long userId) {
        QueryWrapper<UserBehavior> queryWrapper = new QueryWrapper<>();
        queryWrapper
                .select("target_type AS targetType", "SUM(score) AS score")
                .eq("user_id", userId)
                .groupBy("target_type")
                .orderByDesc("score");
        return listMaps(queryWrapper);
    }

    private Integer defaultScore(String behaviorType) {
        if (!StringUtils.hasText(behaviorType)) {
            return 1;
        }
        return switch (behaviorType.trim().toUpperCase()) {
            case "SEARCH" -> 2;
            case "FAVORITE" -> 3;
            case "SAVE_ROUTE" -> 5;
            case "VIEW" -> 1;
            default -> 1;
        };
    }

    private String normalize(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }
}
