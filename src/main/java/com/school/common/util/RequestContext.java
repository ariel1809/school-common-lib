package com.school.common.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

public final class RequestContext {

    private RequestContext() {}

    public static Optional<HttpServletRequest> current() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes sra) {
            return Optional.of(sra.getRequest());
        }
        return Optional.empty();
    }

    public static String clientIp() {
        return current()
                .map(req -> {
                    String forwarded = req.getHeader("X-Forwarded-For");
                    if (forwarded != null && !forwarded.isBlank()) {
                        return forwarded.split(",")[0].trim();
                    }
                    return req.getRemoteAddr();
                })
                .orElse("unknown");
    }

    public static String userAgent() {
        return current().map(req -> req.getHeader("User-Agent")).orElse("unknown");
    }
}
