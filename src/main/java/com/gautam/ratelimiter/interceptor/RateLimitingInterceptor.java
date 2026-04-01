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

@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitingInterceptor implements HandlerInterceptor {
	
	private final AdaptiveRateLimiter adaptiveRateLimiter;
	private final ObjectMapper objectMapper;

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
	 * falling back to X-User-Id header (set by API gateways after authentication).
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
