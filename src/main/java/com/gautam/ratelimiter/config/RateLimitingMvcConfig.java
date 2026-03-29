package com.gautam.ratelimiter.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.gautam.ratelimiter.interceptor.RateLimitingInterceptor;

import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
public class RateLimitingMvcConfig implements WebMvcConfigurer {
	
	private final RateLimitingInterceptor rateLimitingInterceptor;

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(rateLimitingInterceptor)
		.addPathPatterns("/api/**")
		.excludePathPatterns(
			"/api/health",
			"/api/healthz",
			"/api/public/ping",
			"/api/admin/metrics"
		);
	}
}
