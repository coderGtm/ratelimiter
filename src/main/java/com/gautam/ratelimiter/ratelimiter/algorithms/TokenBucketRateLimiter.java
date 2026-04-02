package com.gautam.ratelimiter.ratelimiter.algorithms;

import com.gautam.ratelimiter.ratelimiter.RateLimiter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TokenBucketRateLimiter implements RateLimiter {
	private final String name;
	private final int capacity;
	private final int refillRate;
	private long tokens;
	private long lastRefillTime;

	public TokenBucketRateLimiter(String name, int capacity, int refillRate) {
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
