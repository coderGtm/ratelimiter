package com.gautam.ratelimiter;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Spring Boot application context smoke test.
 *
 * <p>Verifies that the entire Spring application context loads without errors.
 * A failure here typically indicates a misconfigured bean, a missing required
 * property, or a dependency-injection problem that prevents startup.
 */
@SpringBootTest
class RatelimiterApplicationTests {

	/** Asserts that the Spring application context starts successfully. */
	@Test
	void contextLoads() {
	}

}
