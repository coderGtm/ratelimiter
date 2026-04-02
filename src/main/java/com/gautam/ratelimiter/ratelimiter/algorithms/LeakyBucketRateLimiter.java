package com.gautam.ratelimiter.ratelimiter.algorithms;

import com.gautam.ratelimiter.ratelimiter.RateLimiter;

import lombok.extern.slf4j.Slf4j;

/**
 * Leaky-bucket implementation of {@link RateLimiter}.
 *
 * <h2>Algorithm</h2>
 * <p>Incoming requests fill a virtual bucket. The bucket drains ("leaks") at a
 * constant {@code leakRate} (slots per second). A request is admitted if there
 * is room in the bucket (i.e. {@code currentLoad < capacity}) and rejected
 * once the bucket is full. This guarantees a smooth, bounded output rate
 * regardless of how bursty the input is.
 *
 * <h2>Difference from token bucket</h2>
 * <p>Unlike a token bucket, the leaky bucket does <em>not</em> allow burst
 * traffic above the steady-state rate: once the bucket is full, excess requests
 * are immediately dropped rather than absorbed as burst capacity.
 *
 * <h2>Leak strategy</h2>
 * <p>Leaking is <em>lazy</em>: no background thread is used. Every call to
 * {@link #allowRequest()} or {@link #getRemainingPermits()} first computes how
 * many slots have drained since the last check and reduces {@code currentLoad}
 * accordingly before making the admission decision.
 *
 * <h2>Thread safety</h2>
 * <p>Both public methods are {@code synchronized} on the instance, making this
 * class safe for concurrent use.
 *
 * <h2>Example</h2>
 * <pre>{@code
 * // Steady-state limit: 50 req/s, burst queue depth: 50
 * RateLimiter limiter = new LeakyBucketRateLimiter("IP_10.0.0.1", 50, 50);
 * }</pre>
 */
@Slf4j
public class LeakyBucketRateLimiter implements RateLimiter {

	private final String name;

	/** Maximum number of in-flight requests the bucket can hold at once. */
	private final int capacity;

	/** Number of slots drained from the bucket per second. */
	private final int leakRate;

	/** Wall-clock timestamp (ms) of the last leak computation. */
	private long lastLeakTime;

	/** Current number of requests filling the bucket. */
	private long currentLoad;

	/**
	 * Creates a new {@code LeakyBucketRateLimiter} starting with an empty bucket.
	 *
	 * @param name       human-readable identifier used in logs and metrics
	 * @param capacity   maximum bucket depth (= maximum in-flight requests allowed)
	 * @param leakRate   slots drained per second (= sustained throughput limit)
	 */
	public LeakyBucketRateLimiter(String name, int capacity, int leakRate) {
		this.name = name;
		this.capacity = capacity;
		this.leakRate = leakRate;
		this.lastLeakTime = System.currentTimeMillis();
		this.currentLoad = 0;
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Leaks slots accumulated since the last call, then either adds the
	 * request to the bucket (if space is available) or rejects it.
	 */
	@Override
	public synchronized boolean allowRequest() {
		leak();

		if (currentLoad < capacity) {
			currentLoad++;
			log.debug("Leaky Bucket {} allowed request. Load: {}/{}", name, currentLoad, capacity);
			return true;
		}

		log.debug("Leaky Bucket {} blocked request. Queue full: {}/{}", name, currentLoad, capacity);
		return false;
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Leaks slots accumulated since the last call before computing the
	 * remaining capacity.
	 */
	@Override
	public synchronized int getRemainingPermits() {
		leak();
		return (int) (capacity - currentLoad);
	}

	/** {@inheritDoc} */
	@Override
	public String getName() {
		return name;
	}

	/**
	 * Removes slots from {@link #currentLoad} proportional to the time elapsed
	 * since the last leak, without letting the load drop below zero.
	 *
	 * <p>The number of slots to drain is:
	 * {@code floor(elapsedMs / 1000) * leakRate}. The {@link #lastLeakTime}
	 * is advanced only when at least one full second has elapsed, preserving
	 * fractional-second remainder time for the next invocation.
	 */
	private void leak() {
		long now = System.currentTimeMillis();
		long elapsed = now - lastLeakTime;

		long leaked = (elapsed / 1000) * leakRate;

		if (leaked > 0) {
			currentLoad = Math.max(currentLoad - leaked, 0);
			lastLeakTime = now;
			log.debug("Leaky Bucket {} leaked {} requests. New load: {}", name, leaked, currentLoad);
		}
	}
}
		this.name = name;
		this.capacity = capacity;
		this.leakRate = leakRate;
		this.lastLeakTime = System.currentTimeMillis();
		this.currentLoad = 0;
	}

	@Override
	public synchronized boolean allowRequest() {
		leak();

		if (currentLoad < capacity) {
			currentLoad++;
			log.debug("Leaky Bucket {} allowed request. Load: {}/{}", name, currentLoad, capacity);
			return true;
		}

		log.debug("Leaky Bucket {} blocked request. Queue full: {}/{}", name, currentLoad, capacity);
		return false;
	}

	@Override
	public synchronized int getRemainingPermits() {
		leak();
		return (int) (capacity - currentLoad);
	}

	@Override
	public String getName() {
		return name;
	}

	private void leak() {
		long now = System.currentTimeMillis();
		long elapsed = now - lastLeakTime;

		long leaked = (elapsed / 1000) * leakRate;

		if (leaked > 0) {
			currentLoad = Math.max(currentLoad - leaked, 0);
			lastLeakTime = now;
			log.debug("Leaky Bucket {} leaked {} requests. New load: {}", name, leaked, currentLoad);
		}
	}
}
