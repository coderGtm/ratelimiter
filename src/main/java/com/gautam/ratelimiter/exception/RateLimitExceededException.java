package com.gautam.ratelimiter.exception;

public class RateLimitExceededException extends RuntimeException {
	private final int retryAfterSeconds;

	public RateLimitExceededException(String message, int retryAfterSeconds) {
		super(message);
		this.retryAfterSeconds = retryAfterSeconds;
	}

	public RateLimitExceededException(String message) {
		super(message);
		this.retryAfterSeconds = 60;
	}

	public int getRetryAfterSeconds() {
		return this.retryAfterSeconds;
	}
}
