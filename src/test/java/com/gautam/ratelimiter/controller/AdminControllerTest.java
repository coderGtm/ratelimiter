package com.gautam.ratelimiter.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void configReturnsAlgorithm() throws Exception {
		mockMvc.perform(get("/api/admin/config"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.algorithm").value("TOKEN_BUCKET"));
	}

	@Test
	void configReturnsLimits() throws Exception {
		mockMvc.perform(get("/api/admin/config"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.limits.global.requestsPerSecond").value(1000))
			.andExpect(jsonPath("$.limits.perUser.requestsPerSecond").value(100))
			.andExpect(jsonPath("$.limits.perIp.requestsPerSecond").value(100));
	}

	@Test
	void configEndpointIsNotRateLimited() throws Exception {
		// Should never get 429 even with many requests
		for (int i = 0; i < 200; i++) {
			mockMvc.perform(get("/api/admin/config"))
				.andExpect(status().isOk());
		}
	}
}
