package com.gautam.ratelimiter.ratelimiter.algorithms;

import com.gautam.ratelimiter.ratelimiter.RateLimiter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SlidingWindowRateLimiter implements RateLimiter {

	private final String name;
	private final int limit;
	private final int windowSizeMs;
	private int requestCount;
	private long windowStartTime;

	public SlidingWindowRateLimiter(String name, int limit, int windowSizeMs) {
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
