package com.gautam.ratelimiter.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gautam.ratelimiter.ratelimiter.RateLimiterConfig;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

	private final RateLimiterConfig config;

	@GetMapping("/config")
	public ResponseEntity<Map<String, Object>> getConfig() {
		return ResponseEntity.ok(Map.of(
			"algorithm", config.getAlgorithm(),
			"limits", Map.of(
				"global", Map.of("requestsPerSecond", config.getLimits().getGlobal().getRequestsPerSecond()),
				"perUser", Map.of("requestsPerSecond", config.getLimits().getPerUser().getRequestsPerSecond()),
				"perIp", Map.of("requestsPerSecond", config.getLimits().getPerIp().getRequestsPerSecond())
			)
		));
	}
}
