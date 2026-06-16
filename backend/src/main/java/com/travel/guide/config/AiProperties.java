package com.travel.guide.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    private Boolean enabled = false;

    private String provider = "deepseek";

    private String apiKey;

    private String baseUrl = "https://api.deepseek.com";

    private String model = "deepseek-v4-flash";

    private Integer timeoutSeconds = 30;
}
