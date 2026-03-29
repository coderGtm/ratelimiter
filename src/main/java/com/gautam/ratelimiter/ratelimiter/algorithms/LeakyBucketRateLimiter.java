package com.gautam.ratelimiter.ratelimiter.algorithms;

import java.util.concurrent.atomic.AtomicLong;

import com.gautam.ratelimiter.ratelimiter.RateLimiter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LeakyBucketRateLimiter implements RateLimiter {
	
	private final String name;
	private final int capacity;
	private final int leakRate;
	private final AtomicLong lastLeakTime;
	private final AtomicLong currentLoad;

	public LeakyBucketRateLimiter(String name, int capacity, int leakRate) {
		this.name = name;
		this.capacity = capacity;
		this.leakRate = leakRate;
		this.lastLeakTime = new AtomicLong(System.currentTimeMillis());
		this.currentLoad = new AtomicLong(0);
	}

	@Override
	public synchronized boolean allowRequest() {
		leak();

		if (currentLoad.get() < capacity) {
			currentLoad.incrementAndGet();
			log.debug("Leaky Bucket {} allowed request. Load: {}/{}", name, currentLoad.get(), capacity);
			return true;
		}

		log.debug("Leaky Bucket {} blocked request. Queue full: {}/{}", name, currentLoad.get(), capacity);
		return false;
	}

	@Override
	public synchronized int getRemainingPermits() {
		leak();

		return (int) (capacity - currentLoad.get());
	}

	@Override
	public String getName() {
		return name;
	}

	private void leak() {
		long now = System.currentTimeMillis();
		long lastLeak = lastLeakTime.get();
		long elapsed = now - lastLeak;

		long leaked = (elapsed / 1000) * leakRate;

		if (leaked > 0) {
			long newLoad = Math.max(currentLoad.get() - leaked, 0);
			currentLoad.set(newLoad);
			lastLeakTime.set(now);
			log.debug("Leaky Bucket {} leaked {} requests. New load: {}", name, leaked, newLoad);
		}
	}
}
