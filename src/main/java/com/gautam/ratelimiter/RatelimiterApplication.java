package com.gautam.ratelimiter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.gautam.ratelimiter.ratelimiter.RateLimiterConfig;

/**
 * Entry point for the Rate Limiter Spring Boot application.
 *
 * <p>This application provides a configurable, multi-layer HTTP rate-limiting
 * solution built on top of Spring MVC interceptors. Key features:
 * <ul>
 *   <li>Three pluggable algorithms: Token Bucket, Sliding Window, Leaky Bucket.</li>
 *   <li>Independent rate limits per global server, authenticated user, and
 *       client IP address.</li>
 *   <li>Micrometer metrics exported to Prometheus for Grafana dashboards.</li>
 *   <li>Caffeine caches for memory-efficient per-identity limiter storage.</li>
 * </ul>
 *
 * <p>Configuration lives under the {@code rate-limiter.*} namespace in
 * {@code application.yml}. The {@link RateLimiterConfig} properties class is
 * explicitly enabled here with {@link EnableConfigurationProperties} so that
 * it is available as a Spring bean throughout the context.
 *
 * @see RateLimiterConfig
 * @see com.gautam.ratelimiter.ratelimiter.AdaptiveRateLimiter
 */
@SpringBootApplication
@EnableConfigurationProperties(RateLimiterConfig.class)
public class RatelimiterApplication {

	/**
	 * Bootstraps the Spring application context and starts the embedded
	 * web server.
	 *
	 * @param args command-line arguments forwarded to {@link SpringApplication}
	 */
	public static void main(String[] args) {
		SpringApplication.run(RatelimiterApplication.class, args);
	}

}
