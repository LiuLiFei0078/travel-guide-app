package com.travel.guide;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("com.travel.guide.mapper")
@SpringBootApplication
public class TravelGuideBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(TravelGuideBackendApplication.class, args);
	}

}
