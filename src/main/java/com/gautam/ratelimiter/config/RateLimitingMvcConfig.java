package com.gautam.ratelimiter.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.gautam.ratelimiter.interceptor.RateLimitingInterceptor;

import lombok.RequiredArgsConstructor;

/**
 * Spring MVC configuration that registers the
 * {@link RateLimitingInterceptor} and defines which URL paths it guards.
 *
 * <h2>Path rules</h2>
 * <ul>
 *   <li><b>Included:</b> {@code /api/**} – all API endpoints are rate-limited
 *       by default.</li>
 *   <li><b>Excluded:</b> {@code /api/public/**} – publicly accessible
 *       endpoints that do not require rate limiting (e.g. health probes).</li>
 *   <li><b>Excluded:</b> {@code /api/admin/**} – internal administrative
 *       endpoints; access should be controlled by network policy rather than
 *       client-facing rate limits.</li>
 * </ul>
 *
 * <p>Additional exclusions (e.g. actuator, metrics) should be added to the
 * {@code excludePathPatterns} list here.
 */
@Configuration
@RequiredArgsConstructor
public class RateLimitingMvcConfig implements WebMvcConfigurer {

	private final RateLimitingInterceptor rateLimitingInterceptor;

	/**
	 * Registers {@link RateLimitingInterceptor} with Spring MVC and applies
	 * the include/exclude path pattern rules described in the class-level
	 * documentation.
	 *
	 * @param registry the interceptor registry provided by the framework
	 */
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(rateLimitingInterceptor)
		.addPathPatterns("/api/**")
		.excludePathPatterns(
			"/api/public/**",
			"/api/admin/**"
		);
	}
}
