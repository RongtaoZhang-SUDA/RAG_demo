package com.suda.ragassistant.infra.ratelimit;

import com.suda.ragassistant.common.config.RateLimitProperties;
import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    private final StringRedisTemplate stringRedisTemplate;
    private final RateLimitProperties properties;

    public RateLimitService(StringRedisTemplate stringRedisTemplate, RateLimitProperties properties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.properties = properties;
    }

    public RateLimitDecision evaluate(String clientId, String sessionId) {
        if (!properties.isEnabled()) {
            return new RateLimitDecision(RateLimitMode.NORMAL, 0);
        }
        String key = "ratelimit:" + safe(clientId) + ":" + safe(sessionId);
        try {
            Long count = stringRedisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                stringRedisTemplate.expire(key, Duration.ofSeconds(properties.getWindowSeconds()));
            }
            int current = count == null ? 0 : count.intValue();
            if (current >= properties.getBlockThreshold()) {
                return new RateLimitDecision(RateLimitMode.BLOCKED, current);
            }
            if (current >= properties.getDegradeThreshold()) {
                return new RateLimitDecision(RateLimitMode.DEGRADED, current);
            }
            return new RateLimitDecision(RateLimitMode.NORMAL, current);
        }
        catch (Exception ignored) {
            return new RateLimitDecision(RateLimitMode.NORMAL, 0);
        }
    }

    private String safe(String value) {
        return value == null ? "unknown" : value.replace(":", "_");
    }
}
