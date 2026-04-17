package com.suda.ragassistant.infra.cache;

import com.suda.ragassistant.common.config.ChatProperties;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class HotAnswerCacheService {

    private final StringRedisTemplate stringRedisTemplate;
    private final ChatProperties chatProperties;
    private final Map<String, String> localCache = new ConcurrentHashMap<>();

    public HotAnswerCacheService(StringRedisTemplate stringRedisTemplate, ChatProperties chatProperties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.chatProperties = chatProperties;
    }

    public Optional<String> get(String cacheKey) {
        String local = localCache.get(cacheKey);
        if (local != null) {
            return Optional.of(local);
        }
        try {
            String value = stringRedisTemplate.opsForValue().get(cacheKey);
            if (value != null) {
                localCache.put(cacheKey, value);
            }
            return Optional.ofNullable(value);
        }
        catch (Exception ignored) {
            return Optional.ofNullable(local);
        }
    }

    public void put(String cacheKey, String answer) {
        localCache.put(cacheKey, answer);
        try {
            stringRedisTemplate.opsForValue().set(
                    cacheKey,
                    answer,
                    Duration.ofSeconds(chatProperties.getCacheTtlSeconds()));
        }
        catch (Exception ignored) {
            // Ignore redis write failure and keep local cache as best effort fallback.
        }
    }
}
