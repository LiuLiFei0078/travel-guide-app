package com.travel.guide.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "amap")
public class AmapProperties {

    private Boolean enabled = false;

    private String webServiceKey;

    private String baseUrl = "https://restapi.amap.com";

    private Integer timeoutSeconds = 15;
}