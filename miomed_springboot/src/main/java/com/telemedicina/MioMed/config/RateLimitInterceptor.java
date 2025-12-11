package com.telemedicina.MioMed.config;

import com.telemedicina.MioMed.service.RateLimitingService;
import com.telemedicina.MioMed.service.RateLimitingService.ActionType;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.security.Principal;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    @Autowired
    private RateLimitingService rateLimitingService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestUri = request.getRequestURI();
        String key = getIdentifier(request);

        ActionType type = determineActionType(requestUri);
        Bucket tokenBucket = rateLimitingService.resolveBucket(key, type);
        ConsumptionProbe probe = tokenBucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            response.addHeader("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));
            return true;
        } else {
            long waitForRefill = probe.getNanosToWaitForRefill() / 1_000_000_000;
            response.addHeader("X-Rate-Limit-Retry-After-Seconds", String.valueOf(waitForRefill));
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.getWriter().write("Troppe richieste. Riprova tra " + waitForRefill + " secondi.");
            return false;
        }
    }

    private ActionType determineActionType(String uri) {
        if (uri.contains("/upload") || uri.contains("/documento")) {
            return ActionType.HEAVY_UPLOAD;
        } else if (uri.startsWith("/users/register") || uri.startsWith("/doctors/request")) {
            return ActionType.GENERAL_PUBLIC;
        } else {
            return ActionType.API_DATA;
        }
    }

    private String getIdentifier(HttpServletRequest request) {
        Principal principal = request.getUserPrincipal();

        if (principal != null) {
            return principal.getName();
        }

        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0];
    }
}