package com.gautam.ratelimiter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.gautam.ratelimiter.ratelimiter.RateLimiterConfig;

@SpringBootApplication
@EnableConfigurationProperties(RateLimiterConfig.class)
public class RatelimiterApplication {

	public static void main(String[] args) {
		SpringApplication.run(RatelimiterApplication.class, args);
	}

}
