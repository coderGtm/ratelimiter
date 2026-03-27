package com.gautam.ratelimiter.ratelimiter;

public interface RateLimiter {
	String getName();

	boolean allowRequest();

	int getRemainingPermits();
}
