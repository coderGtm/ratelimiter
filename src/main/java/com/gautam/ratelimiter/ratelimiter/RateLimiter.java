package com.gautam.ratelimiter.ratelimiter;

/**
 * Core abstraction for all rate-limiting algorithms in this application.
 *
 * <p>A {@code RateLimiter} controls how many requests a single logical entity
 * (e.g. a user, an IP address, or the global server) is allowed to make within
 * a rolling time window. Implementations decide <em>how</em> that window and
 * its budget are managed (token bucket, sliding window, leaky bucket, etc.).
 *
 * <p>All method implementations must be thread-safe, as a single limiter
 * instance is typically shared across concurrent request threads.
 *
 * @see TokenBucketRateLimiter
 * @see SlidingWindowRateLimiter
 * @see LeakyBucketRateLimiter
 */
public interface RateLimiter {

	/**
	 * Returns the human-readable identifier for this limiter instance.
	 *
	 * <p>The name is used in log messages and metrics tags so that operators
	 * can distinguish which limiter fired. Typical values are {@code "GLOBAL"},
	 * {@code "USER_alice"}, or {@code "IP_192.168.1.1"}.
	 *
	 * @return non-null, non-empty name unique to this limiter instance
	 */
	String getName();

	/**
	 * Attempts to consume one permit from this rate limiter.
	 *
	 * <p>Returns {@code true} if the request is within the allowed rate and
	 * the caller should proceed. Returns {@code false} if the limit has been
	 * exhausted; the caller should reject the request (typically with HTTP 429).
	 *
	 * <p>This method must be thread-safe: concurrent calls from multiple
	 * threads must not corrupt the limiter's internal state.
	 *
	 * @return {@code true} if the request is permitted, {@code false} if the
	 *         rate limit has been exceeded
	 */
	boolean allowRequest();

	/**
	 * Returns the number of additional requests that are currently permitted
	 * before the rate limit kicks in.
	 *
	 * <p>This value is a <em>snapshot</em>; it may change immediately after
	 * being read in a multi-threaded environment. It is intended for
	 * informational use (e.g. populating the {@code X-RateLimit-Remaining}
	 * response header) rather than for admission control.
	 *
	 * @return remaining permit count, {@code 0} when the limiter is exhausted
	 */
	int getRemainingPermits();
}
