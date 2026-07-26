package com.example.marginsapi.config;

import com.example.marginsapi.dto.book.GoogleBooksSearchResponse;
import com.example.marginsapi.dto.book.GoogleBooksVolumeItem;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;
import java.util.Optional;

@Configuration
@RequiredArgsConstructor
public class CacheConfig {

    private final BookApiProperties bookApiProperties;

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        Duration ttl = Optional.ofNullable(bookApiProperties.cacheTtl())
                .orElse(Duration.ofHours(1));

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .entryTtl(ttl);

        RedisCacheConfiguration searchConfig = defaultConfig.serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                        new JacksonJsonRedisSerializer<>(GoogleBooksSearchResponse.class)));

        RedisCacheConfiguration volumeConfig = defaultConfig.serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                        new JacksonJsonRedisSerializer<>(GoogleBooksVolumeItem.class)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withCacheConfiguration("googleBooksSearch", searchConfig)
                .withCacheConfiguration("googleBooksVolume", volumeConfig)
                .build();
    }
}