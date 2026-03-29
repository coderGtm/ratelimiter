package com.gautam.ratelimiter.ratelimiter;

import org.springframework.stereotype.Component;

import com.gautam.ratelimiter.ratelimiter.algorithms.LeakyBucketRateLimiter;
import com.gautam.ratelimiter.ratelimiter.algorithms.SlidingWindowRateLimiter;
import com.gautam.ratelimiter.ratelimiter.algorithms.TokenBucketRateLimiter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class RateLimiterFactory {
	
	public enum Algorithm {
		TOKEN_BUCKET,
		SLIDING_WINDOW,
		LEAKY_BUCKET
	}

	public RateLimiter create(String name, Algorithm algorithm, int requestsPerSecond) {
		return switch (algorithm) {
			case TOKEN_BUCKET -> new TokenBucketRateLimiter(
				name,
				requestsPerSecond,
				requestsPerSecond
			);

			case SLIDING_WINDOW -> new SlidingWindowRateLimiter(
				name,
				requestsPerSecond,
				1000
			);

			case LEAKY_BUCKET -> new LeakyBucketRateLimiter(
				name,
				requestsPerSecond,
				requestsPerSecond
			);
		};
	}

	public RateLimiter create(String name, String algorithmStr, int requestsPerSecond) {
		try {
			Algorithm algo = Algorithm.valueOf(algorithmStr.toUpperCase());
			return create(name, algo, requestsPerSecond);
		} catch (IllegalArgumentException e) {
			log.warn("Unknown algorithm: {}. Defaulting to TOKEN_BUCKET", algorithmStr);
			return create(name, Algorithm.TOKEN_BUCKET, requestsPerSecond);
		}
	}
}
