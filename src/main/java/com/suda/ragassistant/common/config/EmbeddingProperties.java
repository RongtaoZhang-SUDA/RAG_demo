package com.suda.ragassistant.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.embedding")
public class EmbeddingProperties {

    private String provider = "openai-compatible";
    private int localDimensions = 256;

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public int getLocalDimensions() {
        return localDimensions;
    }

    public void setLocalDimensions(int localDimensions) {
        this.localDimensions = localDimensions;
    }
}
