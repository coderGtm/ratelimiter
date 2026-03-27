package com.gautam.ratelimiter;

public interface RateLimiter {
	String getName();

	boolean allowRequest();

	int getRemainingPermits();
}
