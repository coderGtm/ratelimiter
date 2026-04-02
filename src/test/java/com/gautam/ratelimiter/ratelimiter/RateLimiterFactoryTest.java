package com.gautam.ratelimiter.ratelimiter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.gautam.ratelimiter.ratelimiter.RateLimiterFactory.Algorithm;
import com.gautam.ratelimiter.ratelimiter.algorithms.LeakyBucketRateLimiter;
import com.gautam.ratelimiter.ratelimiter.algorithms.SlidingWindowRateLimiter;
import com.gautam.ratelimiter.ratelimiter.algorithms.TokenBucketRateLimiter;

class RateLimiterFactoryTest {

	private final RateLimiterFactory factory = new RateLimiterFactory();

	@Test
	void createsTokenBucket() {
		RateLimiter limiter = factory.create("test", Algorithm.TOKEN_BUCKET, 100);
		assertThat(limiter).isInstanceOf(TokenBucketRateLimiter.class);
		assertThat(limiter.getName()).isEqualTo("test");
	}

	@Test
	void createsSlidingWindow() {
		RateLimiter limiter = factory.create("test", Algorithm.SLIDING_WINDOW, 100);
		assertThat(limiter).isInstanceOf(SlidingWindowRateLimiter.class);
	}

	@Test
	void createsLeakyBucket() {
		RateLimiter limiter = factory.create("test", Algorithm.LEAKY_BUCKET, 100);
		assertThat(limiter).isInstanceOf(LeakyBucketRateLimiter.class);
	}

	@Test
	void createsFromStringAlgorithm() {
		RateLimiter limiter = factory.create("test", "SLIDING_WINDOW", 100);
		assertThat(limiter).isInstanceOf(SlidingWindowRateLimiter.class);
	}

	@Test
	void caseInsensitiveStringAlgorithm() {
		RateLimiter limiter = factory.create("test", "leaky_bucket", 100);
		assertThat(limiter).isInstanceOf(LeakyBucketRateLimiter.class);
	}

	@Test
	void defaultsToTokenBucketForUnknownAlgorithm() {
		RateLimiter limiter = factory.create("test", "UNKNOWN", 100);
		assertThat(limiter).isInstanceOf(TokenBucketRateLimiter.class);
	}
}
