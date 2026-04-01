package com.gautam.ratelimiter.controller;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PingController {

	// Rate-limited: goes through RateLimitingInterceptor
	@GetMapping("/ping")
	public ResponseEntity<Map<String, Object>> ping() {
		return ResponseEntity.ok(Map.of(
			"status", "ok",
			"timestamp", Instant.now().toString()
		));
	}

	// Not rate-limited: excluded in RateLimitingMvcConfig
	@GetMapping("/public/ping")
	public ResponseEntity<Map<String, Object>> publicPing() {
		return ResponseEntity.ok(Map.of(
			"status", "ok",
			"timestamp", Instant.now().toString()
		));
	}
}
