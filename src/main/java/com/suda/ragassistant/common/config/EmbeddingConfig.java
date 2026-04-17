package com.suda.ragassistant.common.config;

import com.suda.ragassistant.infra.embedding.LocalHashEmbeddingModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class EmbeddingConfig {

    @Bean
    @Primary
    @ConditionalOnProperty(prefix = "app.embedding", name = "provider", havingValue = "local-hash")
    public EmbeddingModel localHashEmbeddingModel(EmbeddingProperties embeddingProperties) {
        return new LocalHashEmbeddingModel(embeddingProperties);
    }
}
