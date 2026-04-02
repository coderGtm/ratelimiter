package com.gautam.ratelimiter.ratelimiter.algorithms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LeakyBucketRateLimiterTest {

	@Test
	void allowsRequestsUpToCapacity() {
		var limiter = new LeakyBucketRateLimiter("test", 5, 5);

		for (int i = 0; i < 5; i++) {
			assertThat(limiter.allowRequest()).isTrue();
		}
	}

	@Test
	void blocksWhenBucketIsFull() {
		var limiter = new LeakyBucketRateLimiter("test", 3, 3);

		for (int i = 0; i < 3; i++) {
			limiter.allowRequest();
		}

		assertThat(limiter.allowRequest()).isFalse();
	}

	@Test
	void remainingPermitsDecreasesWithRequests() {
		var limiter = new LeakyBucketRateLimiter("test", 10, 10);
		assertThat(limiter.getRemainingPermits()).isEqualTo(10);

		limiter.allowRequest();
		assertThat(limiter.getRemainingPermits()).isEqualTo(9);
	}

	@Test
	void leaksAfterOneSecond() throws InterruptedException {
		var limiter = new LeakyBucketRateLimiter("test", 5, 5);

		// Fill the bucket
		for (int i = 0; i < 5; i++) {
			limiter.allowRequest();
		}
		assertThat(limiter.allowRequest()).isFalse();

		// Wait for leak
		Thread.sleep(1100);

		assertThat(limiter.allowRequest()).isTrue();
	}

	@Test
	void loadDoesNotGoBelowZero() throws InterruptedException {
		var limiter = new LeakyBucketRateLimiter("test", 5, 5);

		// Don't add any load, wait for leak
		Thread.sleep(1100);

		// Remaining should still be capacity
		assertThat(limiter.getRemainingPermits()).isEqualTo(5);
	}

	@Test
	void nameIsReturned() {
		var limiter = new LeakyBucketRateLimiter("my-bucket", 10, 10);
		assertThat(limiter.getName()).isEqualTo("my-bucket");
	}
}
