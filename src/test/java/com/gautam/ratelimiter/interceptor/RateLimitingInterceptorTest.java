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

@SpringBootTest(properties = {
	"rate-limiter.limits.per-ip.requests-per-second=5",
	"rate-limiter.limits.per-user.requests-per-second=3",
	"rate-limiter.limits.global.requests-per-second=10000"
})
@AutoConfigureMockMvc
class RateLimitingInterceptorTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void returnsRateLimitRemainingHeader() throws Exception {
		mockMvc.perform(get("/api/ping").header("X-Forwarded-For", "10.99.99.1"))
			.andExpect(status().isOk())
			.andExpect(header().exists("X-RateLimit-Remaining"));
	}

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

	@Test
	void publicEndpointsAreNotRateLimited() throws Exception {
		for (int i = 0; i < 20; i++) {
			mockMvc.perform(get("/api/public/ping"))
				.andExpect(status().isOk());
		}
	}
}
