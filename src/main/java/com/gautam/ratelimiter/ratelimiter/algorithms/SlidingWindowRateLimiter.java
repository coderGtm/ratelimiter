package com.gautam.ratelimiter.ratelimiter.algorithms;

import com.gautam.ratelimiter.ratelimiter.RateLimiter;

import lombok.extern.slf4j.Slf4j;

/**
 * Fixed (tumbling) window implementation of {@link RateLimiter}.
 *
 * <h2>Algorithm</h2>
 * <p>Requests are counted within a fixed-duration window. Once {@code limit}
 * requests have been admitted within the current window, all further requests
 * are rejected until the window resets. The window resets automatically on the
 * next call after {@code windowSizeMs} milliseconds have elapsed since the
 * window started.
 *
 * <h2>Trade-offs</h2>
 * <p>This algorithm is simple and memory-efficient (only one counter and one
 * timestamp are maintained). Its main drawback is the <em>boundary burst</em>
 * problem: a client can send {@code limit} requests just before the window
 * resets and another {@code limit} requests immediately after, effectively
 * doubling the allowed burst at window boundaries. For smoother enforcement
 * consider the token bucket or leaky bucket algorithms.
 *
 * <h2>Thread safety</h2>
 * <p>Both public methods are {@code synchronized} on the instance, making this
 * class safe for concurrent use.
 *
 * <h2>Example</h2>
 * <pre>{@code
 * // Allow at most 60 requests per minute
 * RateLimiter limiter = new SlidingWindowRateLimiter("user-123", 60, 60_000);
 * }</pre>
 */
@Slf4j
public class SlidingWindowRateLimiter implements RateLimiter {

	private final String name;

	/** Maximum number of requests allowed within a single window. */
	private final int limit;

	/** Time window duration in milliseconds. */
	private final int windowSizeMs;

	/** Number of requests admitted in the current window. */
	private int requestCount;

	/** Wall-clock timestamp (ms) at which the current window started. */
	private long windowStartTime;

	/**
	 * Creates a new {@code SlidingWindowRateLimiter} with a fresh window.
	 *
	 * @param name         human-readable identifier used in logs and metrics
	 * @param limit        maximum requests allowed per window
	 * @param windowSizeMs length of the window in milliseconds
	 */
	public SlidingWindowRateLimiter(String name, int limit, int windowSizeMs) {
		this.name = name;
		this.limit = limit;
		this.windowSizeMs = windowSizeMs;
		this.requestCount = 0;
		this.windowStartTime = System.currentTimeMillis();
	}

	/** {@inheritDoc} */
	@Override
	public String getName() {
		return name;
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Resets the window counter if the current window has expired, then
	 * either admits the request (incrementing the counter) or blocks it if
	 * the window's budget has already been exhausted.
	 */
	@Override
	public synchronized boolean allowRequest() {
		checkAndResetWindow();

		if (requestCount < limit) {
			requestCount++;
			log.debug("Sliding window {} allowed request. Count {}/{}", name, requestCount, limit);
			return true;
		}

		log.debug("Sliding window {} blocked request. Limit {} reached", name, limit);
		return false;
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Resets the window counter if the current window has expired before
	 * computing the remaining capacity.
	 */
	@Override
	public synchronized int getRemainingPermits() {
		checkAndResetWindow();
		return limit - requestCount;
	}

	/**
	 * Resets the request counter and advances the window start time if the
	 * current window has expired.
	 *
	 * <p>Note that the window snaps to the current moment when it resets rather
	 * than advancing in fixed multiples. This means a period of inactivity does
	 * not cause accumulated "debt" windows.
	 */
	private void checkAndResetWindow() {
		long now = System.currentTimeMillis();

		if (now - windowStartTime >= windowSizeMs) {
			requestCount = 0;
			windowStartTime = now;
			log.debug("Sliding window {} reset", name);
		}
	}
}
		this.name = name;
		this.limit = limit;
		this.windowSizeMs = windowSizeMs;
		this.requestCount = 0;
		this.windowStartTime = System.currentTimeMillis();
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public synchronized boolean allowRequest() {
		checkAndResetWindow();

		if (requestCount < limit) {
			requestCount++;
			log.debug("Sliding window {} allowed request. Count {}/{}", name, requestCount, limit);
			return true;
		}

		log.debug("Sliding window {} blocked request. Limit {} reached", name, limit);
		return false;
	}

	@Override
	public synchronized int getRemainingPermits() {
		checkAndResetWindow();
		return limit - requestCount;
	}
	
	private void checkAndResetWindow() {
		long now = System.currentTimeMillis();

		if (now - windowStartTime >= windowSizeMs) {
			requestCount = 0;
			windowStartTime = now;
			log.debug("Sliding window {} reset", name);
		}
	}
}
