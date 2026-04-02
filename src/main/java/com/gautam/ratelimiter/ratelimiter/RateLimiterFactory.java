package com.gautam.ratelimiter.ratelimiter;

import org.springframework.stereotype.Component;

import com.gautam.ratelimiter.ratelimiter.algorithms.LeakyBucketRateLimiter;
import com.gautam.ratelimiter.ratelimiter.algorithms.SlidingWindowRateLimiter;
import com.gautam.ratelimiter.ratelimiter.algorithms.TokenBucketRateLimiter;

import lombok.extern.slf4j.Slf4j;

/**
 * Factory that creates {@link RateLimiter} instances for the algorithm chosen
 * at runtime.
 *
 * <p>This is the single place in the codebase responsible for mapping an
 * {@link Algorithm} enum value to a concrete implementation class, so adding a
 * new algorithm requires only a new {@code case} branch here plus the
 * corresponding implementation class.
 *
 * <p>The factory is a Spring-managed {@code @Component} so it can be injected
 * wherever new limiter instances need to be created (primarily by
 * {@link AdaptiveRateLimiter}).
 */
@Slf4j
@Component
public class RateLimiterFactory {

	/**
	 * Enumeration of the rate-limiting algorithms supported by this application.
	 *
	 * <p>The string representation of each constant is used as the value of
	 * {@link RateLimiterConfig#getAlgorithm()}, making it easy to select an
	 * algorithm via configuration without changing any code.
	 */
	public enum Algorithm {
		/**
		 * Tokens accumulate at a fixed rate up to a maximum capacity.
		 * Requests consume one token each; requests arriving when the bucket is empty
		 * are rejected. Allows short bursts up to the bucket capacity.
		 *
		 * @see TokenBucketRateLimiter
		 */
		TOKEN_BUCKET,

		/**
		 * Counts requests within a fixed-size time window. When the window expires
		 * the counter resets to zero. Simple to reason about; may allow a
		 * burst at window boundaries.
		 *
		 * @see SlidingWindowRateLimiter
		 */
		SLIDING_WINDOW,

		/**
		 * Requests fill a bucket that drains at a constant rate. Excess requests
		 * are rejected (dropped) when the bucket is full, producing a smooth,
		 * constant output rate with no burst allowance.
		 *
		 * @see LeakyBucketRateLimiter
		 */
		LEAKY_BUCKET
	}

	/**
	 * Creates a new {@link RateLimiter} configured for the given algorithm and rate.
	 *
	 * <p>The {@code requestsPerSecond} value is interpreted differently by each
	 * algorithm:
	 * <ul>
	 *   <li><b>TOKEN_BUCKET</b> – used as both the bucket capacity and the
	 *       per-second refill rate, so the bucket starts full and refills
	 *       completely each second.</li>
	 *   <li><b>SLIDING_WINDOW</b> – the maximum number of requests allowed inside
	 *       a fixed 1 000 ms window.</li>
	 *   <li><b>LEAKY_BUCKET</b> – used as both the bucket capacity and the
	 *       per-second leak rate.</li>
	 * </ul>
	 *
	 * @param name              human-readable identifier embedded in log messages
	 *                          and metrics tags (e.g. {@code "GLOBAL"}, {@code "USER_alice"})
	 * @param algorithm         which algorithm implementation to instantiate
	 * @param requestsPerSecond throughput budget in requests per second
	 * @return a freshly created, ready-to-use {@link RateLimiter}
	 */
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

	/**
	 * Convenience overload that accepts the algorithm name as a {@link String}.
	 *
	 * <p>The lookup is case-insensitive. If the string does not match any known
	 * {@link Algorithm} constant a warning is logged and the factory falls back
	 * to {@link Algorithm#TOKEN_BUCKET}.
	 *
	 * @param name              human-readable identifier for the new limiter
	 * @param algorithmStr      algorithm name (e.g. {@code "SLIDING_WINDOW"})
	 * @param requestsPerSecond throughput budget in requests per second
	 * @return a freshly created {@link RateLimiter}
	 */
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
