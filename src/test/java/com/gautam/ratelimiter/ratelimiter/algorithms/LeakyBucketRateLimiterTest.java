package com.gautam.ratelimiter.ratelimiter.algorithms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link LeakyBucketRateLimiter}.
 *
 * <p>These tests verify leaky-bucket semantics:
 * <ul>
 *   <li>Requests fill the bucket up to its capacity.</li>
 *   <li>Requests are blocked once the bucket is full.</li>
 *   <li>The remaining-permit counter reflects current bucket load.</li>
 *   <li>The bucket drains (leaks) at the configured rate after one second.</li>
 *   <li>Bucket load never goes below zero during idle periods.</li>
 * </ul>
 *
 * <p>Time-sensitive tests use a {@code Thread.sleep} of 1 100 ms to reliably
 * trigger at least one full second of leaking.
 */
class LeakyBucketRateLimiterTest {

	/** Verifies that exactly {@code capacity} requests are admitted when the bucket is empty. */
	@Test
	void allowsRequestsUpToCapacity() {
		var limiter = new LeakyBucketRateLimiter("test", 5, 5);

		for (int i = 0; i < 5; i++) {
			assertThat(limiter.allowRequest()).isTrue();
		}
	}

	/** Verifies that once the bucket is full, additional requests are rejected. */
	@Test
	void blocksWhenBucketIsFull() {
		var limiter = new LeakyBucketRateLimiter("test", 3, 3);

		for (int i = 0; i < 3; i++) {
			limiter.allowRequest();
		}

		assertThat(limiter.allowRequest()).isFalse();
	}

	/** Verifies that {@code getRemainingPermits()} decreases as the bucket fills up. */
	@Test
	void remainingPermitsDecreasesWithRequests() {
		var limiter = new LeakyBucketRateLimiter("test", 10, 10);
		assertThat(limiter.getRemainingPermits()).isEqualTo(10);

		limiter.allowRequest();
		assertThat(limiter.getRemainingPermits()).isEqualTo(9);
	}

	/**
	 * Verifies that bucket load drains after one second, allowing a previously
	 * rejected request to be admitted.
	 */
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

	/** Verifies that bucket load is floored at zero and does not go negative during idle time. */
	@Test
	void loadDoesNotGoBelowZero() throws InterruptedException {
		var limiter = new LeakyBucketRateLimiter("test", 5, 5);

		// Don't add any load, wait for leak
		Thread.sleep(1100);

		// Remaining should still be capacity
		assertThat(limiter.getRemainingPermits()).isEqualTo(5);
	}

	/** Verifies that {@link LeakyBucketRateLimiter#getName()} returns the value passed at construction. */
	@Test
	void nameIsReturned() {
		var limiter = new LeakyBucketRateLimiter("my-bucket", 10, 10);
		assertThat(limiter.getName()).isEqualTo("my-bucket");
	}
}
