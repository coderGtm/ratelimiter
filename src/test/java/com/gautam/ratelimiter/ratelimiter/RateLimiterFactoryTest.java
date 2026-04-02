package com.gautam.ratelimiter.ratelimiter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.gautam.ratelimiter.ratelimiter.RateLimiterFactory.Algorithm;
import com.gautam.ratelimiter.ratelimiter.algorithms.LeakyBucketRateLimiter;
import com.gautam.ratelimiter.ratelimiter.algorithms.SlidingWindowRateLimiter;
import com.gautam.ratelimiter.ratelimiter.algorithms.TokenBucketRateLimiter;

/**
 * Unit tests for {@link RateLimiterFactory}.
 *
 * <p>Verifies that the factory produces the correct {@link RateLimiter}
 * implementation for each {@link Algorithm} enum value and that the
 * string-based overload handles both valid names (case-insensitively) and
 * unknown names (defaulting to {@link TokenBucketRateLimiter}).
 */
class RateLimiterFactoryTest {

	private final RateLimiterFactory factory = new RateLimiterFactory();

	/** Factory creates a {@link TokenBucketRateLimiter} when TOKEN_BUCKET is requested. */
	@Test
	void createsTokenBucket() {
		RateLimiter limiter = factory.create("test", Algorithm.TOKEN_BUCKET, 100);
		assertThat(limiter).isInstanceOf(TokenBucketRateLimiter.class);
		assertThat(limiter.getName()).isEqualTo("test");
	}

	/** Factory creates a {@link SlidingWindowRateLimiter} when SLIDING_WINDOW is requested. */
	@Test
	void createsSlidingWindow() {
		RateLimiter limiter = factory.create("test", Algorithm.SLIDING_WINDOW, 100);
		assertThat(limiter).isInstanceOf(SlidingWindowRateLimiter.class);
	}

	/** Factory creates a {@link LeakyBucketRateLimiter} when LEAKY_BUCKET is requested. */
	@Test
	void createsLeakyBucket() {
		RateLimiter limiter = factory.create("test", Algorithm.LEAKY_BUCKET, 100);
		assertThat(limiter).isInstanceOf(LeakyBucketRateLimiter.class);
	}

	/** String overload resolves a valid algorithm name to the correct implementation. */
	@Test
	void createsFromStringAlgorithm() {
		RateLimiter limiter = factory.create("test", "SLIDING_WINDOW", 100);
		assertThat(limiter).isInstanceOf(SlidingWindowRateLimiter.class);
	}

	/** String overload accepts lower-case algorithm names (case-insensitive lookup). */
	@Test
	void caseInsensitiveStringAlgorithm() {
		RateLimiter limiter = factory.create("test", "leaky_bucket", 100);
		assertThat(limiter).isInstanceOf(LeakyBucketRateLimiter.class);
	}

	/** String overload falls back to TOKEN_BUCKET when an unknown algorithm name is provided. */
	@Test
	void defaultsToTokenBucketForUnknownAlgorithm() {
		RateLimiter limiter = factory.create("test", "UNKNOWN", 100);
		assertThat(limiter).isInstanceOf(TokenBucketRateLimiter.class);
	}
}
