package com.gautam.ratelimiter.ratelimiter.algorithms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link SlidingWindowRateLimiter}.
 *
 * <p>These tests verify fixed-window semantics:
 * <ul>
 *   <li>Requests up to the configured limit are admitted within one window.</li>
 *   <li>The ({@code limit + 1})-th request in the same window is rejected.</li>
 *   <li>The remaining-permit counter tracks consumption correctly.</li>
 *   <li>The counter resets to zero after the window expires.</li>
 * </ul>
 *
 * <p>Time-sensitive tests use a short {@code Thread.sleep} chosen to be
 * comfortably larger than the window duration to avoid flakes on slow CI.
 */
class SlidingWindowRateLimiterTest {

	/** Verifies that exactly {@code limit} requests are admitted within a single window. */
	@Test
	void allowsRequestsUpToLimit() {
		var limiter = new SlidingWindowRateLimiter("test", 5, 1000);

		for (int i = 0; i < 5; i++) {
			assertThat(limiter.allowRequest()).isTrue();
		}
	}

	/** Verifies that the ({@code limit + 1})-th request within the same window is rejected. */
	@Test
	void blocksAfterLimitReached() {
		var limiter = new SlidingWindowRateLimiter("test", 3, 1000);

		for (int i = 0; i < 3; i++) {
			limiter.allowRequest();
		}

		assertThat(limiter.allowRequest()).isFalse();
	}

	/** Verifies that {@code getRemainingPermits()} reflects requests consumed in the current window. */
	@Test
	void remainingPermitsDecreasesWithRequests() {
		var limiter = new SlidingWindowRateLimiter("test", 10, 1000);
		assertThat(limiter.getRemainingPermits()).isEqualTo(10);

		limiter.allowRequest();
		assertThat(limiter.getRemainingPermits()).isEqualTo(9);
	}

	/**
	 * Verifies that the window resets after its duration elapses, re-admitting
	 * requests that were previously blocked.
	 */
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

	/** Verifies that {@link SlidingWindowRateLimiter#getName()} returns the value passed at construction. */
	@Test
	void nameIsReturned() {
		var limiter = new SlidingWindowRateLimiter("my-window", 10, 1000);
		assertThat(limiter.getName()).isEqualTo("my-window");
	}
}
