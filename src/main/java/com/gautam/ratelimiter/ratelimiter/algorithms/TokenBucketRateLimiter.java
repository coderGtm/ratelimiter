package com.gautam.ratelimiter.ratelimiter.algorithms;

import com.gautam.ratelimiter.ratelimiter.RateLimiter;

import lombok.extern.slf4j.Slf4j;

/**
 * Token-bucket implementation of {@link RateLimiter}.
 *
 * <h2>Algorithm</h2>
 * <p>The bucket starts full and holds up to {@code capacity} tokens.
 * Each admitted request consumes one token. Tokens are replenished at a
 * constant {@code refillRate} (tokens per second) so that, over time, the
 * average throughput is bounded by {@code refillRate} req/s while still
 * allowing short bursts up to {@code capacity} requests.
 *
 * <h2>Refill strategy</h2>
 * <p>Refilling is <em>lazy</em>: no background thread is used. Instead, every
 * call to {@link #allowRequest()} or {@link #getRemainingPermits()} computes
 * how many tokens should have accumulated since the last check and adds them
 * in one step before making the admission decision. The bucket never exceeds
 * its {@code capacity} regardless of how long it has been idle.
 *
 * <h2>Thread safety</h2>
 * <p>Both public methods are {@code synchronized} on the instance, making this
 * class safe to use from multiple concurrent request threads.
 *
 * <h2>Example</h2>
 * <pre>{@code
 * // Allow 100 req/s with burst up to 100
 * RateLimiter limiter = new TokenBucketRateLimiter("API", 100, 100);
 * if (limiter.allowRequest()) {
 *     // process request
 * } else {
 *     // reject with HTTP 429
 * }
 * }</pre>
 */
@Slf4j
public class TokenBucketRateLimiter implements RateLimiter {
	private final String name;

	/** Maximum number of tokens the bucket can hold. */
	private final int capacity;

	/** Number of tokens added to the bucket per second. */
	private final int refillRate;

	/** Current number of available tokens. */
	private long tokens;

	/** Wall-clock timestamp (ms) of the last token refill. */
	private long lastRefillTime;

	/**
	 * Creates a new {@code TokenBucketRateLimiter} that starts with a full bucket.
	 *
	 * @param name       human-readable identifier used in logs and metrics
	 * @param capacity   maximum tokens the bucket can hold (= maximum burst size)
	 * @param refillRate tokens added per second (= sustained throughput limit)
	 */
	public TokenBucketRateLimiter(String name, int capacity, int refillRate) {
		this.name = name;
		this.capacity = capacity;
		this.refillRate = refillRate;
		this.tokens = capacity;
		this.lastRefillTime = System.currentTimeMillis();
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Refills tokens based on elapsed time, then tries to consume one token.
	 * Returns {@code true} and decrements the token count if at least one token
	 * is available; returns {@code false} if the bucket is empty.
	 */
	@Override
	public synchronized boolean allowRequest() {
		refillTokens();

		if (tokens > 0) {
			tokens--;
			log.debug("Token bucket {} allowed request. Tokens remaining: {}", name, tokens);
			return true;
		}

		log.debug("Token bucket {} blocked request. No tokens available.", name);
		return false;
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Refills tokens based on elapsed time before returning the count so
	 * the value reflects what would be available to an incoming request right now.
	 */
	@Override
	public synchronized int getRemainingPermits() {
		refillTokens();
		return (int) Math.min(tokens, Integer.MAX_VALUE);
	}

	/** {@inheritDoc} */
	@Override
	public String getName() {
		return name;
	}

	/**
	 * Adds tokens earned since the last refill without exceeding {@link #capacity}.
	 *
	 * <p>The number of tokens to add is computed as:
	 * {@code floor(elapsedMs / 1000) * refillRate}. The {@link #lastRefillTime}
	 * is advanced only when at least one full second has elapsed, ensuring
	 * fractional-second remainder time is carried over to the next call.
	 */
	private void refillTokens() {
		long now = System.currentTimeMillis();
		long elapsed = now - lastRefillTime;

		long tokensToAdd = (elapsed / 1000) * refillRate;

		if (tokensToAdd > 0) {
			tokens = Math.min(tokens + tokensToAdd, capacity);
			lastRefillTime = now;
		}
	}
}
		this.name = name;
		this.capacity = capacity;
		this.refillRate = refillRate;
		this.tokens = capacity;
		this.lastRefillTime = System.currentTimeMillis();
	}

	@Override
	public synchronized boolean allowRequest() {
		refillTokens();

		if (tokens > 0) {
			tokens--;
			log.debug("Token bucket {} allowed request. Tokens remaining: {}", name, tokens);
			return true;
		}

		log.debug("Token bucket {} blocked request. No tokens available.", name);
		return false;
	}

	@Override
	public synchronized int getRemainingPermits() {
		refillTokens();
		return (int) Math.min(tokens, Integer.MAX_VALUE);
	}

	@Override
	public String getName() {
		return name;
	}

	private void refillTokens() {
		long now = System.currentTimeMillis();
		long elapsed = now - lastRefillTime;

		long tokensToAdd = (elapsed / 1000) * refillRate;

		if (tokensToAdd > 0) {
			tokens = Math.min(tokens + tokensToAdd, capacity);
			lastRefillTime = now;
		}
	}
}
