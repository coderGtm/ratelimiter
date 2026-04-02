package com.gautam.ratelimiter.ratelimiter;

import java.security.Principal;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.gautam.ratelimiter.ratelimiter.RateLimiterFactory.Algorithm;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class AdaptiveRateLimiter {
	private final RateLimiterFactory factory;
	private final RateLimiterConfig config;
	private final MeterRegistry meterRegistry;

	private RateLimiter globalLimiter;

	private final Cache<String, RateLimiter> userLimiters;
	private final Cache<String, RateLimiter> ipLimiters;

	private volatile boolean initialized = false;

	public AdaptiveRateLimiter(RateLimiterFactory factory, RateLimiterConfig config, MeterRegistry meterRegistry) {
		this.factory = factory;
		this.config = config;
		this.meterRegistry = meterRegistry;
		this.userLimiters = Caffeine.newBuilder()
			.expireAfterAccess(5, TimeUnit.MINUTES)
			.maximumSize(10_000)
			.build();
		this.ipLimiters = Caffeine.newBuilder()
			.expireAfterAccess(5, TimeUnit.MINUTES)
			.maximumSize(50_000)
			.build();
	}

	private void ensureInitialized() {
		if (!initialized) {
			synchronized (this) {
				if (!initialized) {
					String algorithmName = config.getAlgorithm();
					Algorithm algorithm = Algorithm.valueOf(algorithmName);

					globalLimiter = factory.create(
						"GLOBAL", 
						algorithm, 
						config.getLimits().getGlobal().getRequestsPerSecond()
					);

					log.info("Adaptive Rate Limiter initialized with algorithm: {}", algorithmName);
					initialized = true;
				}
			}
		}
	}

	public boolean tryConsume(HttpServletRequest request, Principal user) {
		ensureInitialized();

		// Layer 1. Check global limit.
		if (!globalLimiter.allowRequest()) {
			log.warn("Rate limit exceeded: GLOBAL");
			count("global", "blocked");
			return false;
		}
		count("global", "allowed");

		// LAYER 2. Check per-user limit (if authenticated)
		if (user != null) {
			String username = user.getName();
			RateLimiter userLimiter = userLimiters.get(username, key ->
				factory.create(
					"USER_" + key,
					config.getAlgorithm(), 
					config.getLimits().getPerUser().getRequestsPerSecond()
				)
			);

			if (!userLimiter.allowRequest()) {
				log.warn("Rate limit exceeded: USER_{}", username);
				count("user", "blocked");
				return false;
			}
			count("user", "allowed");
		}

		// LAYER 3. Check per-IP limit
		String clientIp = extractClientIp(request);
		RateLimiter ipLimiter = ipLimiters.get(clientIp, key ->
			factory.create(
				"IP_" + clientIp,
				config.getAlgorithm(), 
				config.getLimits().getPerIp().getRequestsPerSecond()
			)
		);

		if (!ipLimiter.allowRequest()) {
			log.warn("Rate limit exceeded: IP_{}", clientIp);
			count("ip", "blocked");
			return false;
		}
		count("ip", "allowed");

		return true;
	}

	private void count(String layer, String result) {
		Counter.builder("ratelimiter.requests")
			.tag("layer", layer)
			.tag("result", result)
			.tag("algorithm", config.getAlgorithm())
			.register(meterRegistry)
			.increment();
	}

	private String extractClientIp(HttpServletRequest request) {
		String xForwardedFor = request.getHeader("X-Forwarded-For");
		if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
			// Format: client, proxy1, proxy2
			return xForwardedFor.split(",")[0].trim();
		}

		String xRealIp = request.getHeader("X-Real-IP");
		if (xRealIp != null && !xRealIp.isEmpty()) {
			return xRealIp;
		}

		return request.getRemoteAddr();
	}

	public int getRemainingPermits(HttpServletRequest request, Principal user) {
		ensureInitialized();

		int globalRemaining = globalLimiter.getRemainingPermits();

		int userRemaining = Integer.MAX_VALUE;
		if (user != null) {
			RateLimiter userLimiter = userLimiters.getIfPresent(user.getName());
			if (userLimiter != null) {
				userRemaining = userLimiter.getRemainingPermits();
			}
		}

		String clientIp = extractClientIp(request);
		int ipRemaining = Integer.MAX_VALUE;
		RateLimiter ipLimiter = ipLimiters.getIfPresent(clientIp);
		if (ipLimiter != null) {
			ipRemaining = ipLimiter.getRemainingPermits();
		}

		return Math.min(globalRemaining, Math.min(userRemaining, ipRemaining));
	}
}
