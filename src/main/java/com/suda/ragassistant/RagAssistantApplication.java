package com.suda.ragassistant;

import com.suda.ragassistant.common.config.ChatProperties;
import com.suda.ragassistant.common.config.EmbeddingProperties;
import com.suda.ragassistant.common.config.RateLimitProperties;
import com.suda.ragassistant.common.config.StorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
@EnableConfigurationProperties({
        StorageProperties.class,
        ChatProperties.class,
        RateLimitProperties.class,
        EmbeddingProperties.class
})
public class RagAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(RagAssistantApplication.class, args);
    }
}
