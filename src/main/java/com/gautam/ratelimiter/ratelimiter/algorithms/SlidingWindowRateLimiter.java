package com.gautam.ratelimiter.ratelimiter.algorithms;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import com.gautam.ratelimiter.ratelimiter.RateLimiter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SlidingWindowRateLimiter implements RateLimiter {

	private final String name;
	private final int limit;
	private final int windowSizeMs;
	private final AtomicInteger requestCount;
	private final AtomicLong windowStartTime;

	public SlidingWindowRateLimiter(String name, int limit, int windowSizeMs) {
		this.name = name;
		this.limit = limit;
		this.windowSizeMs = windowSizeMs;
		this.requestCount = new AtomicInteger(0);
		this.windowStartTime = new AtomicLong(System.currentTimeMillis());
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public boolean allowRequest() {
		checkAndResetWindow();

		if (requestCount.get() < limit) {
			requestCount.incrementAndGet();
			log.debug("Sliding window {} allowed request. Count {}/{}", name, requestCount.get(), limit);
			return true;
		}

		log.debug("Sliding window {} blocked request. Limit {} reached", name, limit);
		return false;
	}

	@Override
	public int getRemainingPermits() {
		checkAndResetWindow();
		return limit - requestCount.get();
	}
	
	private void checkAndResetWindow() {
		long now = System.currentTimeMillis();
		long windowStart = windowStartTime.get();

		if (now - windowStart >= windowSizeMs) {
			requestCount.set(0);
			windowStartTime.set(now);
			log.debug("Slifing window {} reset", name);
		}
	}
}
