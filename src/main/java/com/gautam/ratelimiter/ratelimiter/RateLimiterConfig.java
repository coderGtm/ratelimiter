package com.gautam.ratelimiter.ratelimiter;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Data;

@Data
@ConfigurationProperties(prefix = "rate-limiter")
public class RateLimiterConfig {

	private String algorithm = "TOKEN_BUCKET"; // TOKEN_BUCKET, SLIDING_WINDOW, LEAKY_BUCKET
	private Limits limits = new Limits();
	private Map<String, Integer> excludePaths = new HashMap<>();

	@Data
	public static class Limits {
		private LimitConfig global = new LimitConfig(1000);
		private LimitConfig perUser = new LimitConfig(100);
		private LimitConfig perIp = new LimitConfig(100);
	}

	@Data
	public static class LimitConfig {
		private int requestsPerSecond;
		private int refreshPeriodSeconds = 1;

		public LimitConfig() {}

		public LimitConfig(int requestsPerSecond) {
			this.requestsPerSecond = requestsPerSecond;
		}
	}
}
