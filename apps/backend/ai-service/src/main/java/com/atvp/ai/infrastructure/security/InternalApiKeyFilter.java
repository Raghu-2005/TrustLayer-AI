package com.atvp.ai.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * ai-service has no end-user-facing endpoints — only verification-service
 * calls it, internally. Rather than pull in the full Spring Security +
 * OAuth2 resource server stack for a service with exactly one caller, this
 * is a minimal shared-secret filter (see verification-service's
 * AiServiceClient, which sends this same header). Full mTLS between
 * internal services is a Phase 3 hardening item (see
 * docs/07-DEPLOYMENT-ARCHITECTURE.md); this is the pragmatic Phase 2
 * baseline, not a placeholder — it does actually block unauthenticated
 * callers today.
 */
@Component
public class InternalApiKeyFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-Internal-Api-Key";

    private final String expectedKey;

    public InternalApiKeyFilter(@Value("${atvp.internal-api-key}") String expectedKey) {
        this.expectedKey = expectedKey;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/actuator/") || path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs")) {
            chain.doFilter(request, response);
            return;
        }

        String provided = request.getHeader(HEADER);
        if (expectedKey == null || expectedKey.isBlank() || !expectedKey.equals(provided)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"missing or invalid " + HEADER + "\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
