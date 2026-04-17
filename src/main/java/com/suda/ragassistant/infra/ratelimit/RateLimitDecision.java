package com.suda.ragassistant.infra.ratelimit;

public record RateLimitDecision(
        RateLimitMode mode,
        int requestCount
) {

    public boolean isDegraded() {
        return mode == RateLimitMode.DEGRADED;
    }

    public boolean isBlocked() {
        return mode == RateLimitMode.BLOCKED;
    }
}
