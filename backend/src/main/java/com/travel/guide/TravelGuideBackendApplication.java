package com.travel.guide;

import com.travel.guide.config.AiProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@MapperScan("com.travel.guide.mapper")
@EnableConfigurationProperties(AiProperties.class)
@SpringBootApplication
public class TravelGuideBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(TravelGuideBackendApplication.class, args);
	}

}
