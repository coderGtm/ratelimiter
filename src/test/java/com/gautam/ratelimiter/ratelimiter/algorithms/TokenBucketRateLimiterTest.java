package com.gautam.ratelimiter.ratelimiter.algorithms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TokenBucketRateLimiterTest {

	@Test
	void allowsRequestsUpToCapacity() {
		var limiter = new TokenBucketRateLimiter("test", 5, 5);

		for (int i = 0; i < 5; i++) {
			assertThat(limiter.allowRequest()).isTrue();
		}
	}

	@Test
	void blocksAfterCapacityExhausted() {
		var limiter = new TokenBucketRateLimiter("test", 3, 3);

		for (int i = 0; i < 3; i++) {
			limiter.allowRequest();
		}

		assertThat(limiter.allowRequest()).isFalse();
	}

	@Test
	void remainingPermitsDecreasesWithRequests() {
		var limiter = new TokenBucketRateLimiter("test", 10, 10);
		assertThat(limiter.getRemainingPermits()).isEqualTo(10);

		limiter.allowRequest();
		assertThat(limiter.getRemainingPermits()).isEqualTo(9);
	}

	@Test
	void refillsTokensAfterOneSecond() throws InterruptedException {
		var limiter = new TokenBucketRateLimiter("test", 5, 5);

		// Exhaust all tokens
		for (int i = 0; i < 5; i++) {
			limiter.allowRequest();
		}
		assertThat(limiter.allowRequest()).isFalse();

		// Wait for refill (1 second)
		Thread.sleep(1100);

		assertThat(limiter.allowRequest()).isTrue();
	}

	@Test
	void refillDoesNotExceedCapacity() throws InterruptedException {
		var limiter = new TokenBucketRateLimiter("test", 5, 5);

		// Use one token
		limiter.allowRequest();

		// Wait longer than needed to refill
		Thread.sleep(2100);

		// Should be capped at capacity
		assertThat(limiter.getRemainingPermits()).isEqualTo(5);
	}

	@Test
	void nameIsReturned() {
		var limiter = new TokenBucketRateLimiter("my-bucket", 10, 10);
		assertThat(limiter.getName()).isEqualTo("my-bucket");
	}
}
