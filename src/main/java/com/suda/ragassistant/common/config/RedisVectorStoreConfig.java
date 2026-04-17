package com.suda.ragassistant.common.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.redis.RedisVectorStore;
import org.springframework.ai.vectorstore.redis.RedisVectorStore.MetadataField;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.data.redis.RedisProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.JedisPooled;

@Configuration
public class RedisVectorStoreConfig {

    @Bean
    @ConditionalOnMissingBean
    public JedisPooled jedisPooled(RedisProperties redisProperties) {
        DefaultJedisClientConfig.Builder builder = DefaultJedisClientConfig.builder()
                .database(redisProperties.getDatabase());
        if (redisProperties.getTimeout() != null) {
            builder.timeoutMillis((int) redisProperties.getTimeout().toMillis());
        }
        if (StringUtils.hasText(redisProperties.getUsername())) {
            builder.user(redisProperties.getUsername());
        }
        if (StringUtils.hasText(redisProperties.getPassword())) {
            builder.password(redisProperties.getPassword());
        }
        return new JedisPooled(new HostAndPort(redisProperties.getHost(), redisProperties.getPort()), builder.build());
    }

    @Bean
    @ConditionalOnMissingBean(VectorStore.class)
    public VectorStore vectorStore(
            JedisPooled jedisPooled,
            EmbeddingModel embeddingModel,
            EmbeddingProperties embeddingProperties
    ) {
        return RedisVectorStore.builder(jedisPooled, embeddingModel)
                .indexName("rag-kb-index")
                .prefix("rag:kbs:")
                .metadataFields(
                        MetadataField.tag("kbId"),
                        MetadataField.tag("documentId"),
                        MetadataField.tag("chunkId"),
                        MetadataField.text("filename"),
                        MetadataField.numeric("chunkIndex"))
                .initializeSchema("local-hash".equalsIgnoreCase(embeddingProperties.getProvider()))
                .build();
    }
}
