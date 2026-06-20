package com.travel.guide.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.guide.config.AiProperties;
import com.travel.guide.service.AiChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiChatServiceImpl implements AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final AiProperties aiProperties;

    private final HttpClient httpClient;

    public AiChatServiceImpl(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(aiTimeoutSeconds()))
                .build();
    }

    @Override
    public String chat(String prompt) {
        return chat(prompt, false);
    }

    @Override
    public JsonNode chatJson(String prompt) {
        String content = chat(prompt, true);
        try {
            return OBJECT_MAPPER.readTree(extractJsonObject(content));
        } catch (Exception ex) {
            throw new IllegalStateException("AI 返回格式解析失败，请稍后重试");
        }
    }

    private String chat(String prompt, boolean jsonMode) {
        validateAiConfig();
        if (!StringUtils.hasText(prompt)) {
            throw new IllegalArgumentException("AI 提示词不能为空");
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", aiModel());
            payload.put("messages", List.of(Map.of("role", "user", "content", prompt)));
            payload.put("temperature", 0.7);
            payload.put("stream", false);
            if (jsonMode) {
                payload.put("response_format", Map.of("type", "json_object"));
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(chatCompletionsUrl()))
                    .timeout(Duration.ofSeconds(aiTimeoutSeconds()))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + aiProperties.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(OBJECT_MAPPER.writeValueAsString(payload), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("AI 服务调用失败：status={}", response.statusCode());
                if (response.statusCode() == 401 || response.statusCode() == 403) {
                    throw new IllegalStateException("AI 服务认证失败，请检查 API Key 配置");
                }
                throw new IllegalStateException("AI 服务调用失败，请稍后重试");
            }

            JsonNode root = OBJECT_MAPPER.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText();
            if (!StringUtils.hasText(content)) {
                throw new IllegalStateException("AI 返回内容为空，请稍后重试");
            }
            return content;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("AI 服务调用异常：{}", sanitizeExceptionMessage(ex));
            throw new IllegalStateException("AI 服务调用失败，请稍后重试");
        }
    }

    private void validateAiConfig() {
        if (!Boolean.TRUE.equals(aiProperties.getEnabled()) || !StringUtils.hasText(aiProperties.getApiKey())) {
            throw new IllegalStateException("AI 服务未启用或未配置 Key");
        }
    }

    private String aiModel() {
        return StringUtils.hasText(aiProperties.getModel()) ? aiProperties.getModel().trim() : "deepseek-v4-flash";
    }

    private int aiTimeoutSeconds() {
        int timeout = aiProperties.getTimeoutSeconds() == null ? 30 : aiProperties.getTimeoutSeconds();
        return Math.max(10, Math.min(timeout, 120));
    }

    private String chatCompletionsUrl() {
        String baseUrl = StringUtils.hasText(aiProperties.getBaseUrl())
                ? aiProperties.getBaseUrl().trim()
                : "https://api.deepseek.com";
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl.endsWith("/chat/completions") ? baseUrl : baseUrl + "/chat/completions";
    }

    private String extractJsonObject(String content) {
        String text = content.trim();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```(?:json)?\\s*", "");
            text = text.replaceFirst("\\s*```$", "");
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("AI response is not a JSON object");
        }
        return text.substring(start, end + 1);
    }

    private String sanitizeExceptionMessage(Exception ex) {
        String message = ex.getMessage();
        if (!StringUtils.hasText(message)) {
            return ex.getClass().getSimpleName();
        }
        return message.length() > 180 ? message.substring(0, 180) + "..." : message;
    }
}
