package com.gautam.ratelimiter.exception;

/**
 * Unchecked exception thrown when an inbound request exceeds a configured
 * rate limit.
 *
 * <p>This exception carries a {@link #retryAfterSeconds} hint that callers
 * should surface to API consumers via the standard {@code Retry-After}
 * HTTP response header so they know when it is safe to retry.
 *
 * <p>In practice, rate-limit enforcement in this application is handled
 * directly by {@link com.gautam.ratelimiter.interceptor.RateLimitingInterceptor},
 * which writes the HTTP 429 response inline rather than throwing. This class
 * exists as a convenience for components that prefer exception-based flow
 * control or for use in unit tests.
 */
public class RateLimitExceededException extends RuntimeException {

	/** Suggested number of seconds the client should wait before retrying. */
	private final int retryAfterSeconds;

	/**
	 * Creates the exception with a descriptive message and a custom retry
	 * delay.
	 *
	 * @param message          human-readable explanation of which limit was
	 *                         exceeded (included in logs and API error bodies)
	 * @param retryAfterSeconds number of seconds the caller should wait before
	 *                          sending the next request
	 */
	public RateLimitExceededException(String message, int retryAfterSeconds) {
		super(message);
		this.retryAfterSeconds = retryAfterSeconds;
	}

	/**
	 * Creates the exception with a descriptive message and the default
	 * retry delay of 60 seconds.
	 *
	 * @param message human-readable explanation of which limit was exceeded
	 */
	public RateLimitExceededException(String message) {
		super(message);
		this.retryAfterSeconds = 60;
	}

	/**
	 * Returns how many seconds the caller should wait before retrying.
	 *
	 * <p>This value should be written to the {@code Retry-After} HTTP header
	 * in the error response so API clients can back off correctly.
	 *
	 * @return positive number of seconds to wait, or {@code 60} when the
	 *         default constructor was used
	 */
	public int getRetryAfterSeconds() {
		return this.retryAfterSeconds;
	}
}
