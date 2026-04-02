package com.gautam.ratelimiter.interceptor;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.gautam.ratelimiter.ratelimiter.AdaptiveRateLimiter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

/**
 * Spring MVC interceptor that enforces rate limits on every matched HTTP request.
 *
 * <p>This interceptor is registered in
 * {@link com.gautam.ratelimiter.config.RateLimitingMvcConfig} and applied to
 * all paths under {@code /api/**} except {@code /api/public/**} and
 * {@code /api/admin/**}.
 *
 * <h2>Request lifecycle</h2>
 * <ol>
 *   <li>Resolve the caller's identity via {@link #resolveUser}.</li>
 *   <li>Ask {@link AdaptiveRateLimiter#tryConsume} whether the request is
 *       within the allowed rate for all active layers.</li>
 *   <li>If admitted, attach the {@code X-RateLimit-Remaining} response header
 *       and return {@code true} to allow further handler processing.</li>
 *   <li>If rejected, write a JSON 429 error body inline and return
 *       {@code false} to stop the handler chain.</li>
 * </ol>
 *
 * <h2>Response headers</h2>
 * <ul>
 *   <li>{@code X-RateLimit-Remaining} – number of requests still allowed in
 *       the current window (present on all responses, {@code 0} on 429s).</li>
 *   <li>{@code Retry-After} – seconds until the client may retry; set to
 *       {@code 60} on 429 responses.</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitingInterceptor implements HandlerInterceptor {

	private final AdaptiveRateLimiter adaptiveRateLimiter;
	private final ObjectMapper objectMapper;

	/**
	 * Intercepts the request before it reaches the controller.
	 *
	 * <p>Delegates admission control to {@link AdaptiveRateLimiter}. On
	 * success, the remaining-permits count is added as a response header. On
	 * failure, a 429 JSON response is written and processing is halted.
	 *
	 * @param request  the current HTTP request
	 * @param response the current HTTP response
	 * @param handler  the chosen handler object (not used here)
	 * @return {@code true} to continue the handler chain; {@code false} if the
	 *         rate limit was exceeded and the response has already been written
	 * @throws Exception if writing the error response fails
	 */
	@Override
	public boolean preHandle(HttpServletRequest request,
							HttpServletResponse response,
							Object handler) throws Exception {

		Principal user = resolveUser(request);

		if (!adaptiveRateLimiter.tryConsume(request, user)) {
			return sendRateLimitExceeded(request, response);
		}

		int remaining = adaptiveRateLimiter.getRemainingPermits(request, user);
		response.addHeader("X-RateLimit-Remaining", String.valueOf(remaining));

		return true;
	}

	/**
	 * Writes a standardised HTTP 429 JSON error body and sets the required
	 * rate-limit headers.
	 *
	 * <p>The response body follows the structure:
	 * <pre>{@code
	 * {
	 *   "error":   "TOO_MANY_REQUESTS",
	 *   "message": "Rate limit exceeded. Please retry after 60 seconds.",
	 *   "status":  429,
	 *   "path":    "/api/some/endpoint"
	 * }
	 * }</pre>
	 *
	 * @param request  the current HTTP request (used to populate the path field)
	 * @param response the response to write to
	 * @return always {@code false}, indicating that handler processing should stop
	 * @throws Exception if serializing or writing the response body fails
	 */
	private boolean sendRateLimitExceeded(HttpServletRequest request,
										 HttpServletResponse response) throws Exception {
		response.setStatus(429);
		response.setContentType("application/json");
		response.addHeader("Retry-After", "60");
		response.addHeader("X-RateLimit-Remaining", "0");

		Map<String, Object> errorBody = new HashMap<>();
		errorBody.put("error", "TOO_MANY_REQUESTS");
		errorBody.put("message", "Rate limit exceeded. Please retry after 60 seconds.");
		errorBody.put("status", 429);
		errorBody.put("path", request.getRequestURI());

		String jsonResponse = objectMapper.writeValueAsString(errorBody);
		response.getWriter().write(jsonResponse);
		response.getWriter().flush();

		log.warn("Rate limit exceeded for request: {} {}", request.getMethod(), request.getRequestURI());

		return false;
	}

	/**
	 * Resolves user identity from Spring Security principal first,
	 * falling back to {@code X-User-Id} header (set by API gateways after authentication).
	 *
	 * <p>Resolution order:
	 * <ol>
	 *   <li>{@link HttpServletRequest#getUserPrincipal()} – populated by Spring
	 *       Security when the request is authenticated.</li>
	 *   <li>{@code X-User-Id} request header – a trusted header injected by an
	 *       upstream API gateway after it has validated the caller's identity.</li>
	 *   <li>{@code null} – the request is treated as anonymous; the per-user
	 *       rate-limit layer is skipped.</li>
	 * </ol>
	 *
	 * @param request the current HTTP request
	 * @return the resolved {@link Principal}, or {@code null} for anonymous requests
	 */
	private Principal resolveUser(HttpServletRequest request) {
		Principal principal = request.getUserPrincipal();
		if (principal != null) {
			return principal;
		}

		String userId = request.getHeader("X-User-Id");
		if (userId != null && !userId.isBlank()) {
			return () -> userId;
		}

		return null;
	}
}
