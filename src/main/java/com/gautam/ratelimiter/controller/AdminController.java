package com.gautam.ratelimiter.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gautam.ratelimiter.ratelimiter.RateLimiterConfig;

import lombok.RequiredArgsConstructor;

/**
 * REST controller exposing read-only administrative endpoints for the
 * rate-limiter subsystem.
 *
 * <p>All paths under {@code /api/admin/**} are excluded from rate limiting
 * by {@link com.gautam.ratelimiter.config.RateLimitingMvcConfig}, so these
 * endpoints remain accessible even when the server is under load.
 *
 * <p>Access to this controller should be restricted at the network or
 * security layer (e.g. IP allowlist, Spring Security role) in production
 * environments to prevent information disclosure.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

	private final RateLimiterConfig config;

	/**
	 * Returns the active rate-limiter configuration as a JSON snapshot.
	 *
	 * <p>The response includes the algorithm name and the per-second request
	 * limits for each enforcement layer:
	 * <pre>{@code
	 * {
	 *   "algorithm": "TOKEN_BUCKET",
	 *   "limits": {
	 *     "global":  { "requestsPerSecond": 1000 },
	 *     "perUser": { "requestsPerSecond": 100  },
	 *     "perIp":   { "requestsPerSecond": 100  }
	 *   }
	 * }
	 * }</pre>
	 *
	 * @return HTTP 200 with the current configuration; never empty
	 */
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
