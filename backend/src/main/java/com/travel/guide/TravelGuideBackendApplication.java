package com.travel.guide;

import com.travel.guide.config.AiProperties;
import com.travel.guide.config.AmapProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

@MapperScan("com.travel.guide.mapper")
@EnableConfigurationProperties({AiProperties.class, AmapProperties.class})
@SpringBootApplication
public class TravelGuideBackendApplication {

	private static final Logger log = LoggerFactory.getLogger(TravelGuideBackendApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(TravelGuideBackendApplication.class, args);
	}

	@Bean
	public ApplicationRunner startupLogger(Environment environment, AiProperties aiProperties, AmapProperties amapProperties) {
		return args -> {
			String profiles = environment.getActiveProfiles().length == 0
					? "default"
					: String.join(",", environment.getActiveProfiles());
			String aiStatus = Boolean.TRUE.equals(aiProperties.getEnabled()) ? "已启用" : "未启用";
			String aiKeyStatus = StringUtils.hasText(aiProperties.getApiKey()) ? "已配置" : "未配置";
			String amapStatus = Boolean.TRUE.equals(amapProperties.getEnabled()) ? "已启用" : "未启用";
			String amapKeyStatus = StringUtils.hasText(amapProperties.getWebServiceKey()) ? "已配置" : "未配置";

			log.info("旅游攻略后端服务启动成功");
			log.info("当前运行环境：{}", profiles);
			log.info("AI 配置状态：{}", aiStatus);
			log.info("AI 服务提供商：{}", aiProperties.getProvider());
			log.info("AI 模型：{}", aiProperties.getModel());
			log.info("AI Key：{}", aiKeyStatus);
			log.info("高德 Web 服务配置状态：{}", amapStatus);
			log.info("高德 Web 服务 Key：{}", amapKeyStatus);
		};
	}

}
