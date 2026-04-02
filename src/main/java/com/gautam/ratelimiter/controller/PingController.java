package com.gautam.ratelimiter.controller;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight liveness / connectivity controller used to verify that the
 * server is up and to exercise the rate-limiting pipeline in tests and
 * load-testing scripts.
 *
 * <p>Two variants are exposed:
 * <ul>
 *   <li>{@code GET /api/ping} – <b>rate-limited</b>; passes through
 *       {@link com.gautam.ratelimiter.interceptor.RateLimitingInterceptor}.
 *       Use this endpoint to test that limits are being enforced.</li>
 *   <li>{@code GET /api/public/ping} – <b>not rate-limited</b>; excluded by
 *       {@link com.gautam.ratelimiter.config.RateLimitingMvcConfig}. Suitable
 *       for health probes and load-balancer checks that must never be
 *       throttled.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api")
public class PingController {

	/**
	 * Rate-limited liveness probe.
	 *
	 * <p>Returns a JSON body containing the service status and the current
	 * server timestamp. Requests to this endpoint are subject to global,
	 * per-user, and per-IP rate limits.
	 *
	 * <p>Example response:
	 * <pre>{@code { "status": "ok", "timestamp": "2026-04-02T10:15:30Z" } }</pre>
	 *
	 * @return HTTP 200 with status and ISO-8601 timestamp, or HTTP 429 if the
	 *         rate limit has been exceeded
	 */
	@GetMapping("/ping")
	public ResponseEntity<Map<String, Object>> ping() {
		return ResponseEntity.ok(Map.of(
			"status", "ok",
			"timestamp", Instant.now().toString()
		));
	}

	/**
	 * Unrestricted liveness probe, excluded from rate limiting.
	 *
	 * <p>Identical response format to {@link #ping()} but this endpoint is
	 * deliberately excluded from rate-limit enforcement so that infrastructure
	 * health checks always receive a response regardless of current load.
	 *
	 * @return HTTP 200 with status and ISO-8601 timestamp; never HTTP 429
	 */
	@GetMapping("/public/ping")
	public ResponseEntity<Map<String, Object>> publicPing() {
		return ResponseEntity.ok(Map.of(
			"status", "ok",
			"timestamp", Instant.now().toString()
		));
	}
}
