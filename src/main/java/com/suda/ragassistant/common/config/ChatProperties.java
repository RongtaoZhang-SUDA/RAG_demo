package com.suda.ragassistant.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.chat")
public class ChatProperties {

    private int defaultTopK = 5;
    private int maxTopK = 8;
    private int historyTurns = 6;
    private long firstTokenTimeoutMs = 2500L;
    private long sseTimeoutMs = 60000L;
    private long cacheTtlSeconds = 3600L;

    public int getDefaultTopK() {
        return defaultTopK;
    }

    public void setDefaultTopK(int defaultTopK) {
        this.defaultTopK = defaultTopK;
    }

    public int getMaxTopK() {
        return maxTopK;
    }

    public void setMaxTopK(int maxTopK) {
        this.maxTopK = maxTopK;
    }

    public int getHistoryTurns() {
        return historyTurns;
    }

    public void setHistoryTurns(int historyTurns) {
        this.historyTurns = historyTurns;
    }

    public long getFirstTokenTimeoutMs() {
        return firstTokenTimeoutMs;
    }

    public void setFirstTokenTimeoutMs(long firstTokenTimeoutMs) {
        this.firstTokenTimeoutMs = firstTokenTimeoutMs;
    }

    public long getSseTimeoutMs() {
        return sseTimeoutMs;
    }

    public void setSseTimeoutMs(long sseTimeoutMs) {
        this.sseTimeoutMs = sseTimeoutMs;
    }

    public long getCacheTtlSeconds() {
        return cacheTtlSeconds;
    }

    public void setCacheTtlSeconds(long cacheTtlSeconds) {
        this.cacheTtlSeconds = cacheTtlSeconds;
    }
}
