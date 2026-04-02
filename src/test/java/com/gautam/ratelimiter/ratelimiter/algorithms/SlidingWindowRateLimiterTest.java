package com.gautam.ratelimiter.ratelimiter.algorithms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SlidingWindowRateLimiterTest {

	@Test
	void allowsRequestsUpToLimit() {
		var limiter = new SlidingWindowRateLimiter("test", 5, 1000);

		for (int i = 0; i < 5; i++) {
			assertThat(limiter.allowRequest()).isTrue();
		}
	}

	@Test
	void blocksAfterLimitReached() {
		var limiter = new SlidingWindowRateLimiter("test", 3, 1000);

		for (int i = 0; i < 3; i++) {
			limiter.allowRequest();
		}

		assertThat(limiter.allowRequest()).isFalse();
	}

	@Test
	void remainingPermitsDecreasesWithRequests() {
		var limiter = new SlidingWindowRateLimiter("test", 10, 1000);
		assertThat(limiter.getRemainingPermits()).isEqualTo(10);

		limiter.allowRequest();
		assertThat(limiter.getRemainingPermits()).isEqualTo(9);
	}

	@Test
	void resetsAfterWindowExpires() throws InterruptedException {
		var limiter = new SlidingWindowRateLimiter("test", 3, 500);

		// Exhaust limit
		for (int i = 0; i < 3; i++) {
			limiter.allowRequest();
		}
		assertThat(limiter.allowRequest()).isFalse();

		// Wait for window to reset
		Thread.sleep(600);

		assertThat(limiter.allowRequest()).isTrue();
		assertThat(limiter.getRemainingPermits()).isEqualTo(2);
	}

	@Test
	void nameIsReturned() {
		var limiter = new SlidingWindowRateLimiter("my-window", 10, 1000);
		assertThat(limiter.getName()).isEqualTo("my-window");
	}
}
