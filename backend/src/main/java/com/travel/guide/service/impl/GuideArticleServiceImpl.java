package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.guide.entity.City;
import com.travel.guide.entity.GuideArticle;
import com.travel.guide.mapper.GuideArticleMapper;
import com.travel.guide.service.AiChatService;
import com.travel.guide.service.CityService;
import com.travel.guide.service.GuideArticleService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class GuideArticleServiceImpl extends ServiceImpl<GuideArticleMapper, GuideArticle> implements GuideArticleService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final AiChatService aiChatService;

    private final CityService cityService;

    public GuideArticleServiceImpl(AiChatService aiChatService, CityService cityService) {
        this.aiChatService = aiChatService;
        this.cityService = cityService;
    }

    @Override
    public GuideArticle generateGuideArticleByAi(GuideArticle guideArticle, String cityName) {
        if (guideArticle == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (!StringUtils.hasText(guideArticle.getTitle())) {
            throw new IllegalArgumentException("攻略标题不能为空");
        }

        String resolvedCityName = resolveCityName(guideArticle.getCityId(), cityName);
        if (!StringUtils.hasText(resolvedCityName)) {
            throw new IllegalArgumentException("城市不能为空");
        }

        GuideArticle result = new GuideArticle();
        BeanUtils.copyProperties(guideArticle, result);

        boolean needsSummary = !StringUtils.hasText(result.getSummary());
        boolean needsContent = !StringUtils.hasText(result.getContent());
        boolean needsTags = !StringUtils.hasText(result.getTags());
        if (!needsSummary && !needsContent && !needsTags) {
            return result;
        }

        String aiContent = aiChatService.chat(buildGuideArticlePrompt(resolvedCityName, result));
        JsonNode aiJson = parseAiJsonResponse(aiContent);

        if (aiJson == null) {
            String fallbackContent = cleanPlainText(aiContent);
            if (needsContent && StringUtils.hasText(fallbackContent)) {
                result.setContent(fallbackContent);
            }
            if (needsSummary && StringUtils.hasText(fallbackContent)) {
                result.setSummary(firstChars(fallbackContent, 80));
            }
            return result;
        }

        if (needsSummary) {
            String summary = textValue(aiJson, "summary");
            if (StringUtils.hasText(summary)) {
                result.setSummary(summary);
            }
        }
        if (needsContent) {
            String content = textValue(aiJson, "content");
            if (StringUtils.hasText(content)) {
                result.setContent(content);
            }
        }
        if (needsTags) {
            String tags = textValue(aiJson, "tags");
            if (StringUtils.hasText(tags)) {
                result.setTags(tags);
            }
        }

        return result;
    }

    private String resolveCityName(Long cityId, String cityName) {
        if (StringUtils.hasText(cityName)) {
            return cityName.trim();
        }
        if (cityId == null) {
            return null;
        }
        City city = cityService.getById(cityId);
        if (city == null) {
            throw new IllegalArgumentException("城市不存在");
        }
        return city.getName();
    }

    private String buildGuideArticlePrompt(String cityName, GuideArticle guideArticle) {
        String tags = StringUtils.hasText(guideArticle.getTags()) ? guideArticle.getTags() : "未填写";
        return """
                请为旅游攻略 App 生成一篇攻略内容，并只返回 JSON。

                城市：%s
                攻略标题：%s
                标签或主题：%s

                返回格式：
                {
                  "summary": "50到100字摘要",
                  "content": "600到1200字正文",
                  "tags": "3到6个中文标签，用逗号分隔"
                }

                要求：
                1. 只返回 JSON，不要 Markdown 代码块。
                2. 中文输出。
                3. 内容适合旅游攻略 App。
                4. 正文可以包含小标题、行程建议、适合人群、游玩亮点、注意事项。
                5. 不要编造过于具体的票价、营业时间、电话。
                6. 不要出现“作为AI”等表述。
                """.formatted(cityName, guideArticle.getTitle().trim(), tags) + """

                补充格式要求：
                1. content 使用自然中文段落换行。
                2. 小标题请直接写普通中文标题并单独成行，不要使用 ##、###、**、-、* 等 Markdown 符号。
                3. 不要返回 Markdown 代码块，不要返回 ```json 包裹。
                4. summary、tags、content 都只填写纯文本内容。
                """;
    }

    private JsonNode parseAiJsonResponse(String content) {
        try {
            return OBJECT_MAPPER.readTree(extractJsonObject(content));
        } catch (Exception ex) {
            return null;
        }
    }

    private String extractJsonObject(String content) {
        String text = cleanPlainText(content);
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("AI response is not a JSON object");
        }
        return text.substring(start, end + 1);
    }

    private String cleanPlainText(String content) {
        if (!StringUtils.hasText(content)) {
            return "";
        }
        String text = content.trim();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```(?:json)?\\s*", "");
            text = text.replaceFirst("\\s*```$", "");
        }
        return text.trim();
    }

    private String textValue(JsonNode node, String field) {
        if (node == null || !node.has(field)) {
            return null;
        }
        String value = node.path(field).asText();
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String firstChars(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength);
    }
}
