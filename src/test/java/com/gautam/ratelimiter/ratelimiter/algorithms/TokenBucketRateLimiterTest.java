package com.gautam.ratelimiter.ratelimiter.algorithms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TokenBucketRateLimiter}.
 *
 * <p>These tests verify the core token-bucket semantics:
 * <ul>
 *   <li>Requests are admitted up to the bucket capacity.</li>
 *   <li>Requests are blocked once tokens run out.</li>
 *   <li>The remaining-permit counter decrements correctly.</li>
 *   <li>Tokens are refilled after one second has passed.</li>
 *   <li>Refill is capped at the configured capacity.</li>
 * </ul>
 *
 * <p>Tests that need to verify time-based refill behaviour use a short
 * {@code Thread.sleep} to advance wall-clock time. The sleep duration is
 * intentionally longer than the minimum required (e.g. 1 100 ms instead of
 * exactly 1 000 ms) to avoid flakiness on slow CI machines.
 */
class TokenBucketRateLimiterTest {

	/**
	 * Verifies that exactly {@code capacity} requests are admitted when the
	 * bucket starts full.
	 */
	@Test
	void allowsRequestsUpToCapacity() {
		var limiter = new TokenBucketRateLimiter("test", 5, 5);

		for (int i = 0; i < 5; i++) {
			assertThat(limiter.allowRequest()).isTrue();
		}
	}

	/** Verifies that the ({@code capacity + 1})-th request is rejected. */
	@Test
	void blocksAfterCapacityExhausted() {
		var limiter = new TokenBucketRateLimiter("test", 3, 3);

		for (int i = 0; i < 3; i++) {
			limiter.allowRequest();
		}

		assertThat(limiter.allowRequest()).isFalse();
	}

	/** Verifies that {@code getRemainingPermits()} tracks token consumption. */
	@Test
	void remainingPermitsDecreasesWithRequests() {
		var limiter = new TokenBucketRateLimiter("test", 10, 10);
		assertThat(limiter.getRemainingPermits()).isEqualTo(10);

		limiter.allowRequest();
		assertThat(limiter.getRemainingPermits()).isEqualTo(9);
	}

	/**
	 * Verifies that tokens are replenished after the configured refill interval
	 * (1 second), re-admitting requests that were previously blocked.
	 */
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

	/**
	 * Verifies that a bucket idle for longer than one refill cycle is topped
	 * up to {@code capacity} rather than an infinite number of tokens.
	 */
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

	/** Verifies that {@link TokenBucketRateLimiter#getName()} returns the value passed at construction. */
	@Test
	void nameIsReturned() {
		var limiter = new TokenBucketRateLimiter("my-bucket", 10, 10);
		assertThat(limiter.getName()).isEqualTo("my-bucket");
	}
}
