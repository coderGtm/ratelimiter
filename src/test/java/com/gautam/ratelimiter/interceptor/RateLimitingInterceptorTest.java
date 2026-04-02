package com.gautam.ratelimiter.interceptor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integration tests for {@link RateLimitingInterceptor}.
 *
 * <p>The context is started with intentionally low limits so that the
 * blocking behaviour can be triggered quickly without lengthy loops:
 * <ul>
 *   <li>per-IP limit: 5 req/s</li>
 *   <li>per-user limit: 3 req/s</li>
 *   <li>global limit: 10 000 req/s (effectively unlimited for these tests)</li>
 * </ul>
 *
 * <p>Each test that exercises IP blocking uses a unique {@code X-Forwarded-For}
 * value to avoid test-ordering dependencies caused by shared limiter state.
 */
@SpringBootTest(properties = {
	"rate-limiter.limits.per-ip.requests-per-second=5",
	"rate-limiter.limits.per-user.requests-per-second=3",
	"rate-limiter.limits.global.requests-per-second=10000"
})
@AutoConfigureMockMvc
class RateLimitingInterceptorTest {

	@Autowired
	private MockMvc mockMvc;

	/** Verifies that every admitted response carries the {@code X-RateLimit-Remaining} header. */
	@Test
	void returnsRateLimitRemainingHeader() throws Exception {
		mockMvc.perform(get("/api/ping").header("X-Forwarded-For", "10.99.99.1"))
			.andExpect(status().isOk())
			.andExpect(header().exists("X-RateLimit-Remaining"));
	}

	/**
	 * Sends {@code per-IP limit} requests from the same IP, then verifies that
	 * the next request receives HTTP 429 with the expected error body and
	 * {@code Retry-After} header.
	 */
	@Test
	void blocksAfterIpLimitExceeded() throws Exception {
		// Use a unique IP to avoid interference from other tests
		for (int i = 0; i < 5; i++) {
			mockMvc.perform(get("/api/ping")
				.header("X-Forwarded-For", "10.0.0.99"))
				.andExpect(status().isOk());
		}

		// 6th request should be blocked
		mockMvc.perform(get("/api/ping")
			.header("X-Forwarded-For", "10.0.0.99"))
			.andExpect(status().isTooManyRequests())
			.andExpect(jsonPath("$.error").value("TOO_MANY_REQUESTS"))
			.andExpect(header().string("Retry-After", "60"));
	}

	/**
	 * Sends {@code per-user limit} requests from the same user (different IPs to
	 * avoid triggering the IP limit), then verifies that the next request is
	 * rejected with HTTP 429.
	 */
	@Test
	void blocksAfterUserLimitExceeded() throws Exception {
		// Per-user limit is 3 in this test
		for (int i = 0; i < 3; i++) {
			mockMvc.perform(get("/api/ping")
				.header("X-User-Id", "test-user-block")
				.header("X-Forwarded-For", "10.1." + i + ".1"))
				.andExpect(status().isOk());
		}

		// 4th request from same user (different IP) should be blocked
		mockMvc.perform(get("/api/ping")
			.header("X-User-Id", "test-user-block")
			.header("X-Forwarded-For", "10.1.99.1"))
			.andExpect(status().isTooManyRequests());
	}

	/**
	 * Exhausts the limit for one IP, then confirms a request from a different
	 * IP is still admitted, verifying that limiters are tracked independently
	 * per client IP.
	 */
	@Test
	void differentIpsHaveIndependentLimits() throws Exception {
		// Exhaust limit for IP-A
		for (int i = 0; i < 5; i++) {
			mockMvc.perform(get("/api/ping")
				.header("X-Forwarded-For", "10.2.0.1"))
				.andExpect(status().isOk());
		}

		// IP-B should still be allowed
		mockMvc.perform(get("/api/ping")
			.header("X-Forwarded-For", "10.2.0.2"))
			.andExpect(status().isOk());
	}

	/**
	 * Sends 20 consecutive requests to {@code /api/public/ping} and confirms
	 * none result in HTTP 429, verifying the endpoint is correctly excluded
	 * from the interceptor's path patterns.
	 */
	@Test
	void publicEndpointsAreNotRateLimited() throws Exception {
		for (int i = 0; i < 20; i++) {
			mockMvc.perform(get("/api/public/ping"))
				.andExpect(status().isOk());
		}
	}
}
