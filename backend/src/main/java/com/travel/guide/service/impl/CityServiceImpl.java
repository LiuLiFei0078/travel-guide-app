package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.guide.entity.City;
import com.travel.guide.mapper.CityMapper;
import com.travel.guide.service.AiChatService;
import com.travel.guide.service.CityService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CityServiceImpl extends ServiceImpl<CityMapper, City> implements CityService {

    private final AiChatService aiChatService;

    public CityServiceImpl(AiChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    @Override
    public City completeCityInfoByAi(City city) {
        if (city == null || !StringUtils.hasText(city.getName())) {
            throw new IllegalArgumentException("城市名称不能为空");
        }

        City result = new City();
        BeanUtils.copyProperties(city, result);

        String description = cleanPlainText(aiChatService.chat(buildCityDescriptionPrompt(city.getName())));
        if (!StringUtils.hasText(description)) {
            throw new IllegalStateException("AI 返回内容为空，请稍后重试");
        }

        result.setDescription(description);
        return result;
    }

    private String buildCityDescriptionPrompt(String cityName) {
        return """
                请为旅游攻略 App 生成城市介绍。
                城市名称：%s

                要求：
                1. 中文输出。
                2. 150 到 300 字。
                3. 语气自然，适合 App 城市详情页。
                4. 突出城市文化、景点氛围、美食或旅行体验。
                5. 不要 Markdown。
                6. 不要编号。
                7. 只返回正文。
                """.formatted(cityName.trim());
    }

    private String cleanPlainText(String content) {
        if (!StringUtils.hasText(content)) {
            return "";
        }
        String text = content.trim();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```(?:text)?\\s*", "");
            text = text.replaceFirst("\\s*```$", "");
        }
        return text.trim();
    }
}
