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
 * Integration tests for {@link AdminController}.
 *
 * <p>Boots the full Spring context and asserts that:
 * <ul>
 *   <li>The {@code /api/admin/config} endpoint returns the expected algorithm
 *       name and per-layer request limits from {@code application.yml}.</li>
 *   <li>The endpoint is excluded from rate limiting and never returns HTTP 429
 *       even under repeated load.</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerTest {

	@Autowired
	private MockMvc mockMvc;

	/** Config endpoint returns the active algorithm name. */
	@Test
	void configReturnsAlgorithm() throws Exception {
		mockMvc.perform(get("/api/admin/config"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.algorithm").value("TOKEN_BUCKET"));
	}

	/** Config endpoint returns the per-layer request limits as configured in {@code application.yml}. */
	@Test
	void configReturnsLimits() throws Exception {
		mockMvc.perform(get("/api/admin/config"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.limits.global.requestsPerSecond").value(1000))
			.andExpect(jsonPath("$.limits.perUser.requestsPerSecond").value(100))
			.andExpect(jsonPath("$.limits.perIp.requestsPerSecond").value(100));
	}

	/**
	 * Sends 200 consecutive requests to confirm the admin endpoint is excluded
	 * from rate-limit enforcement and never returns HTTP 429.
	 */
	@Test
	void configEndpointIsNotRateLimited() throws Exception {
		// Should never get 429 even with many requests
		for (int i = 0; i < 200; i++) {
			mockMvc.perform(get("/api/admin/config"))
				.andExpect(status().isOk());
		}
	}
}
