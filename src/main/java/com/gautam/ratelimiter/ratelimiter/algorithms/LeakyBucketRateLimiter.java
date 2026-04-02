package com.gautam.ratelimiter.ratelimiter.algorithms;

import com.gautam.ratelimiter.ratelimiter.RateLimiter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LeakyBucketRateLimiter implements RateLimiter {
	
	private final String name;
	private final int capacity;
	private final int leakRate;
	private long lastLeakTime;
	private long currentLoad;

	public LeakyBucketRateLimiter(String name, int capacity, int leakRate) {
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
