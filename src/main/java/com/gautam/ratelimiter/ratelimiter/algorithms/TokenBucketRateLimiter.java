package com.gautam.ratelimiter.ratelimiter.algorithms;

import java.util.concurrent.atomic.AtomicLong;

import com.gautam.ratelimiter.ratelimiter.RateLimiter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TokenBucketRateLimiter implements RateLimiter {
	private final String name;
	private final int capacity;
	private final int refillRate;
	private final AtomicLong tokens;
	private final AtomicLong lastRefillTime;

	public TokenBucketRateLimiter(String name, int capacity, int refillRate) {
		this.name = name;
		this.capacity = capacity;
		this.refillRate = refillRate;
		this.tokens = new AtomicLong(capacity);
		this.lastRefillTime = new AtomicLong(System.currentTimeMillis());
	}

	@Override
	public synchronized boolean allowRequest() {
		refillTokens();

		if (tokens.get() > 0) {
			tokens.decrementAndGet();
			log.debug("Token bucket {} allowed request. Tokens remaining: {}", name, tokens.get());
			return true;
		}

		log.debug("Token bucket {} blocked request. No tokens available.", name);
		return false;
	}

	@Override
	public synchronized int getRemainingPermits() {
		refillTokens();

		return (int) Math.min(tokens.get(), Integer.MAX_VALUE);
	}

	@Override
	public String getName() {
		return name;
	}

	private void refillTokens() {
		long now = System.currentTimeMillis();
		long elapsed = now - lastRefillTime.get();

		long tokensToAdd = (elapsed / 1000) * refillRate;

		if (tokensToAdd > 0) {
			long newTokens = Math.min(tokens.get() + tokensToAdd, capacity);
			tokens.set(newTokens);
			lastRefillTime.set(now);
		}
	}
}
