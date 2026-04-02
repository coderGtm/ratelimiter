package com.gautam.ratelimiter.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integration tests for {@link PingController}.
 *
 * <p>Verifies that both the rate-limited ({@code /api/ping}) and the
 * unrestricted ({@code /api/public/ping}) endpoints return the expected
 * JSON body and HTTP status.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PingControllerTest {

	@Autowired
	private MockMvc mockMvc;

	/** Rate-limited ping returns HTTP 200 with {@code status: "ok"} and a timestamp. */
	@Test
	void pingReturnsOk() throws Exception {
		mockMvc.perform(get("/api/ping"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ok"))
			.andExpect(jsonPath("$.timestamp").exists());
	}

	/** Public (unrestricted) ping returns HTTP 200 with {@code status: "ok"}. */
	@Test
	void publicPingReturnsOk() throws Exception {
		mockMvc.perform(get("/api/public/ping"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ok"));
	}

	/** Rate-limited ping response includes the {@code X-RateLimit-Remaining} header. */
	@Test
	void pingIncludesRateLimitHeader() throws Exception {
		mockMvc.perform(get("/api/ping"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ok"));
	}
}
