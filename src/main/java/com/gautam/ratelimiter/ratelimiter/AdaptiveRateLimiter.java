package com.gautam.ratelimiter.ratelimiter;

import java.security.Principal;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.gautam.ratelimiter.ratelimiter.RateLimiterFactory.Algorithm;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/**
 * Multi-layer rate limiter that enforces independent budgets for the global
 * server, individual authenticated users, and individual client IP addresses.
 *
 * <h2>Layered enforcement</h2>
 * <p>Every inbound request passes through up to three sequential admission
 * gates, evaluated in the order below. The request is rejected as soon as
 * <em>any</em> gate denies it:
 * <ol>
 *   <li><b>Global</b> – protects the whole server from aggregate overload.
 *       The limit is shared by all callers combined.</li>
 *   <li><b>Per-user</b> – applied when a {@link Principal} can be resolved
 *       (either from Spring Security or the {@code X-User-Id} header). Each
 *       distinct username gets its own independent budget.</li>
 *   <li><b>Per-IP</b> – applied to every request. Each unique source IP
 *       address gets its own independent budget.</li>
 * </ol>
 *
 * <h2>Dynamic limiter creation</h2>
 * <p>Per-user and per-IP limiters are created on first access and stored in
 * Caffeine caches with a 5-minute idle expiry to bound memory usage. Up to
 * 10 000 user limiters and 50 000 IP limiters are kept in memory at once.
 *
 * <h2>Lazy initialization</h2>
 * <p>The global limiter is created on the first call to {@link #tryConsume}
 * rather than in the constructor so that the {@link RateLimiterConfig} is
 * certain to have been fully populated with its Spring property values before
 * it is read. A double-checked locking pattern guards the initialization.
 *
 * <h2>Metrics</h2>
 * <p>Every call to {@link #tryConsume} increments a Micrometer counter named
 * {@code ratelimiter.requests} with tags {@code layer} (global / user / ip),
 * {@code result} (allowed / blocked), and {@code algorithm}. These counters
 * are pre-configured for Prometheus scraping via Spring Boot Actuator.
 *
 * @see RateLimiterFactory
 * @see RateLimiterConfig
 */
@Slf4j
@Component
public class AdaptiveRateLimiter {
	private final RateLimiterFactory factory;
	private final RateLimiterConfig config;
	private final MeterRegistry meterRegistry;

	/** Shared limiter applied to every request before per-identity checks. */
	private RateLimiter globalLimiter;

	/**
	 * Cache of per-user limiters keyed by username.
	 * Entries expire after 5 minutes of inactivity, capped at 10 000 entries.
	 */
	private final Cache<String, RateLimiter> userLimiters;

	/**
	 * Cache of per-IP limiters keyed by client IP address.
	 * Entries expire after 5 minutes of inactivity, capped at 50 000 entries.
	 */
	private final Cache<String, RateLimiter> ipLimiters;

	/**
	 * Guards lazy initialization of {@link #globalLimiter}.
	 * Volatile ensures the write is visible to all threads after the
	 * double-checked locking pattern completes.
	 */
	private volatile boolean initialized = false;

	/**
	 * Constructs the {@code AdaptiveRateLimiter} and pre-builds the Caffeine
	 * caches for user and IP limiters. The global limiter is intentionally
	 * <em>not</em> created here; see {@link #ensureInitialized()}.
	 *
	 * @param factory       creates concrete {@link RateLimiter} instances
	 * @param config        supplies algorithm choice and per-layer limits
	 * @param meterRegistry Micrometer registry used for request count metrics
	 */
	public AdaptiveRateLimiter(RateLimiterFactory factory, RateLimiterConfig config, MeterRegistry meterRegistry) {
		this.factory = factory;
		this.config = config;
		this.meterRegistry = meterRegistry;
		this.userLimiters = Caffeine.newBuilder()
			.expireAfterAccess(5, TimeUnit.MINUTES)
			.maximumSize(10_000)
			.build();
		this.ipLimiters = Caffeine.newBuilder()
			.expireAfterAccess(5, TimeUnit.MINUTES)
			.maximumSize(50_000)
			.build();
	}

	/**
	 * Lazily initializes the global limiter using a double-checked locking
	 * pattern. This method is safe to call from multiple threads concurrently.
	 *
	 * <p>The initialization is deferred to the first request so that the
	 * algorithm name and limits in {@link RateLimiterConfig} are guaranteed to
	 * have been bound from external property sources before being read.
	 */
	private void ensureInitialized() {
		if (!initialized) {
			synchronized (this) {
				if (!initialized) {
					String algorithmName = config.getAlgorithm();
					Algorithm algorithm = Algorithm.valueOf(algorithmName);

					globalLimiter = factory.create(
						"GLOBAL", 
						algorithm, 
						config.getLimits().getGlobal().getRequestsPerSecond()
					);

					log.info("Adaptive Rate Limiter initialized with algorithm: {}", algorithmName);
					initialized = true;
				}
			}
		}
	}

	/**
	 * Attempts to admit the given request through all three rate-limit layers.
	 *
	 * <p>The layers are checked in order: global → per-user → per-IP. The
	 * method returns {@code false} and records a "blocked" metric as soon as
	 * any layer rejects the request. If all layers pass, the method returns
	 * {@code true} and records "allowed" metrics for each layer traversed.
	 *
	 * <p>Per-user and per-IP {@link RateLimiter} instances are created on
	 * demand and cached for subsequent requests from the same identity.
	 *
	 * @param request the current HTTP request; used to extract the client IP
	 * @param user    the resolved user principal, or {@code null} for anonymous
	 *                requests (per-user check is skipped in that case)
	 * @return {@code true} if the request is admitted, {@code false} if any
	 *         rate-limit layer has been exhausted
	 */
	public boolean tryConsume(HttpServletRequest request, Principal user) {
		ensureInitialized();

		// Layer 1. Check global limit.
		if (!globalLimiter.allowRequest()) {
			log.warn("Rate limit exceeded: GLOBAL");
			count("global", "blocked");
			return false;
		}
		count("global", "allowed");

		// LAYER 2. Check per-user limit (if authenticated)
		if (user != null) {
			String username = user.getName();
			RateLimiter userLimiter = userLimiters.get(username, key ->
				factory.create(
					"USER_" + key,
					config.getAlgorithm(), 
					config.getLimits().getPerUser().getRequestsPerSecond()
				)
			);

			if (!userLimiter.allowRequest()) {
				log.warn("Rate limit exceeded: USER_{}", username);
				count("user", "blocked");
				return false;
			}
			count("user", "allowed");
		}

		// LAYER 3. Check per-IP limit
		String clientIp = extractClientIp(request);
		RateLimiter ipLimiter = ipLimiters.get(clientIp, key ->
			factory.create(
				"IP_" + clientIp,
				config.getAlgorithm(), 
				config.getLimits().getPerIp().getRequestsPerSecond()
			)
		);

		if (!ipLimiter.allowRequest()) {
			log.warn("Rate limit exceeded: IP_{}", clientIp);
			count("ip", "blocked");
			return false;
		}
		count("ip", "allowed");

		return true;
	}

	/**
	 * Increments the {@code ratelimiter.requests} Micrometer counter.
	 *
	 * @param layer  which enforcement layer fired (global / user / ip)
	 * @param result outcome of the admission decision (allowed / blocked)
	 */
	private void count(String layer, String result) {
		Counter.builder("ratelimiter.requests")
			.tag("layer", layer)
			.tag("result", result)
			.tag("algorithm", config.getAlgorithm())
			.register(meterRegistry)
			.increment();
	}

	/**
	 * Resolves the true client IP address from well-known proxy headers,
	 * falling back to the direct TCP remote address.
	 *
	 * <p>Lookup order:
	 * <ol>
	 *   <li>{@code X-Forwarded-For} – standard header set by most reverse proxies
	 *       and load balancers. Only the first (leftmost) address is used, which
	 *       represents the original client.</li>
	 *   <li>{@code X-Real-IP} – single-value header typically set by nginx.</li>
	 *   <li>{@link HttpServletRequest#getRemoteAddr()} – direct TCP peer address,
	 *       used when neither proxy header is present.</li>
	 * </ol>
	 *
	 * @param request the current HTTP request
	 * @return the resolved client IP address string (never {@code null})
	 */
	private String extractClientIp(HttpServletRequest request) {
		String xForwardedFor = request.getHeader("X-Forwarded-For");
		if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
			// Format: client, proxy1, proxy2
			return xForwardedFor.split(",")[0].trim();
		}

		String xRealIp = request.getHeader("X-Real-IP");
		if (xRealIp != null && !xRealIp.isEmpty()) {
			return xRealIp;
		}

		return request.getRemoteAddr();
	}

	/**
	 * Returns the lowest remaining permit count across all layers relevant to
	 * the given request, intended for use in the {@code X-RateLimit-Remaining}
	 * response header.
	 *
	 * <p>If the per-user or per-IP limiter has never been created (i.e. this is
	 * the very first request from that identity), {@link Integer#MAX_VALUE} is
	 * used as a conservative stand-in so the global remaining count is returned
	 * unchanged.
	 *
	 * <p>This is a <em>read-only</em> snapshot and does <b>not</b> consume a
	 * permit.
	 *
	 * @param request the current HTTP request; used to look up the per-IP limiter
	 * @param user    the resolved user principal, or {@code null} for anonymous
	 * @return the minimum remaining permits across all active layers
	 */
	public int getRemainingPermits(HttpServletRequest request, Principal user) {
		ensureInitialized();

		int globalRemaining = globalLimiter.getRemainingPermits();

		int userRemaining = Integer.MAX_VALUE;
		if (user != null) {
			RateLimiter userLimiter = userLimiters.getIfPresent(user.getName());
			if (userLimiter != null) {
				userRemaining = userLimiter.getRemainingPermits();
			}
		}

		String clientIp = extractClientIp(request);
		int ipRemaining = Integer.MAX_VALUE;
		RateLimiter ipLimiter = ipLimiters.getIfPresent(clientIp);
		if (ipLimiter != null) {
			ipRemaining = ipLimiter.getRemainingPermits();
		}

		return Math.min(globalRemaining, Math.min(userRemaining, ipRemaining));
	}
}
		this.factory = factory;
		this.config = config;
		this.meterRegistry = meterRegistry;
		this.userLimiters = Caffeine.newBuilder()
			.expireAfterAccess(5, TimeUnit.MINUTES)
			.maximumSize(10_000)
			.build();
		this.ipLimiters = Caffeine.newBuilder()
			.expireAfterAccess(5, TimeUnit.MINUTES)
			.maximumSize(50_000)
			.build();
	}

	private void ensureInitialized() {
		if (!initialized) {
			synchronized (this) {
				if (!initialized) {
					String algorithmName = config.getAlgorithm();
					Algorithm algorithm = Algorithm.valueOf(algorithmName);

					globalLimiter = factory.create(
						"GLOBAL", 
						algorithm, 
						config.getLimits().getGlobal().getRequestsPerSecond()
					);

					log.info("Adaptive Rate Limiter initialized with algorithm: {}", algorithmName);
					initialized = true;
				}
			}
		}
	}

	public boolean tryConsume(HttpServletRequest request, Principal user) {
		ensureInitialized();

		// Layer 1. Check global limit.
		if (!globalLimiter.allowRequest()) {
			log.warn("Rate limit exceeded: GLOBAL");
			count("global", "blocked");
			return false;
		}
		count("global", "allowed");

		// LAYER 2. Check per-user limit (if authenticated)
		if (user != null) {
			String username = user.getName();
			RateLimiter userLimiter = userLimiters.get(username, key ->
				factory.create(
					"USER_" + key,
					config.getAlgorithm(), 
					config.getLimits().getPerUser().getRequestsPerSecond()
				)
			);

			if (!userLimiter.allowRequest()) {
				log.warn("Rate limit exceeded: USER_{}", username);
				count("user", "blocked");
				return false;
			}
			count("user", "allowed");
		}

		// LAYER 3. Check per-IP limit
		String clientIp = extractClientIp(request);
		RateLimiter ipLimiter = ipLimiters.get(clientIp, key ->
			factory.create(
				"IP_" + clientIp,
				config.getAlgorithm(), 
				config.getLimits().getPerIp().getRequestsPerSecond()
			)
		);

		if (!ipLimiter.allowRequest()) {
			log.warn("Rate limit exceeded: IP_{}", clientIp);
			count("ip", "blocked");
			return false;
		}
		count("ip", "allowed");

		return true;
	}

	private void count(String layer, String result) {
		Counter.builder("ratelimiter.requests")
			.tag("layer", layer)
			.tag("result", result)
			.tag("algorithm", config.getAlgorithm())
			.register(meterRegistry)
			.increment();
	}

	private String extractClientIp(HttpServletRequest request) {
		String xForwardedFor = request.getHeader("X-Forwarded-For");
		if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
			// Format: client, proxy1, proxy2
			return xForwardedFor.split(",")[0].trim();
		}

		String xRealIp = request.getHeader("X-Real-IP");
		if (xRealIp != null && !xRealIp.isEmpty()) {
			return xRealIp;
		}

		return request.getRemoteAddr();
	}

	public int getRemainingPermits(HttpServletRequest request, Principal user) {
		ensureInitialized();

		int globalRemaining = globalLimiter.getRemainingPermits();

		int userRemaining = Integer.MAX_VALUE;
		if (user != null) {
			RateLimiter userLimiter = userLimiters.getIfPresent(user.getName());
			if (userLimiter != null) {
				userRemaining = userLimiter.getRemainingPermits();
			}
		}

		String clientIp = extractClientIp(request);
		int ipRemaining = Integer.MAX_VALUE;
		RateLimiter ipLimiter = ipLimiters.getIfPresent(clientIp);
		if (ipLimiter != null) {
			ipRemaining = ipLimiter.getRemainingPermits();
		}

		return Math.min(globalRemaining, Math.min(userRemaining, ipRemaining));
	}
}
