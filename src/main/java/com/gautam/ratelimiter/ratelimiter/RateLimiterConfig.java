package com.gautam.ratelimiter.ratelimiter;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Data;

/**
 * Strongly-typed configuration properties for the rate-limiting subsystem.
 *
 * <p>All values are loaded from the {@code rate-limiter.*} namespace in
 * {@code application.yml} (or any other Spring-supported property source).
 * Example YAML:
 *
 * <pre>{@code
 * rate-limiter:
 *   algorithm: TOKEN_BUCKET   # TOKEN_BUCKET | SLIDING_WINDOW | LEAKY_BUCKET
 *   limits:
 *     global:
 *       requests-per-second: 1000
 *     per-user:
 *       requests-per-second: 100
 *     per-ip:
 *       requests-per-second: 100
 * }</pre>
 *
 * @see RateLimiterFactory
 * @see AdaptiveRateLimiter
 */
@Data
@ConfigurationProperties(prefix = "rate-limiter")
public class RateLimiterConfig {

	/**
	 * Name of the rate-limiting algorithm to use across all rate-limiter instances.
	 * Must match one of {@link RateLimiterFactory.Algorithm} (case-insensitive).
	 * Defaults to {@code "TOKEN_BUCKET"}.
	 */
	private String algorithm = "TOKEN_BUCKET"; // TOKEN_BUCKET, SLIDING_WINDOW, LEAKY_BUCKET

	/**
	 * Per-layer request limits applied by {@link AdaptiveRateLimiter}.
	 */
	private Limits limits = new Limits();

	/**
	 * Map of path prefixes to custom per-second request limits that override the
	 * default limits. Keys are Ant-style path patterns; values are requests-per-second.
	 * Currently reserved for future use.
	 */
	private Map<String, Integer> excludePaths = new HashMap<>();

	/**
	 * Aggregates the three independent rate-limit layers: global, per-user, and per-IP.
	 *
	 * <p>Each layer has its own {@link LimitConfig}, allowing operators to tune them
	 * independently. All three layers must pass for a request to be admitted.
	 */
	@Data
	public static class Limits {

		/**
		 * Server-wide ceiling applied to <em>every</em> request regardless of identity.
		 * Default: 1 000 req/s.
		 */
		private LimitConfig global = new LimitConfig(1000);

		/**
		 * Per-authenticated-user limit. Only applied when a {@link java.security.Principal}
		 * can be resolved from the request. Default: 100 req/s.
		 */
		private LimitConfig perUser = new LimitConfig(100);

		/**
		 * Per-source-IP limit, applied to every request (authenticated or not).
		 * Default: 100 req/s.
		 */
		private LimitConfig perIp = new LimitConfig(100);
	}

	/**
	 * Describes the throughput budget for a single rate-limit layer.
	 */
	@Data
	public static class LimitConfig {

		/**
		 * Maximum number of requests allowed per {@link #refreshPeriodSeconds second window}.
		 */
		private int requestsPerSecond;

		/**
		 * Length of the time window in seconds over which {@link #requestsPerSecond}
		 * is measured. Defaults to {@code 1} second.
		 */
		private int refreshPeriodSeconds = 1;

		/** Required no-arg constructor for Spring property binding. */
		public LimitConfig() {}

		/**
		 * Convenience constructor for programmatic creation.
		 *
		 * @param requestsPerSecond maximum requests allowed per second
		 */
		public LimitConfig(int requestsPerSecond) {
			this.requestsPerSecond = requestsPerSecond;
		}
	}
}
