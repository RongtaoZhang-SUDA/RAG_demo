package com.suda.ragassistant.common.web;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientRequestUtils {

    private ClientRequestUtils() {
    }

    public static String resolveClientId(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
