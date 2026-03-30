package com.api.config;

import lombok.extern.slf4j.Slf4j;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.codec.JsonJacksonCodec;
import org.redisson.config.Config;
import org.redisson.spring.cache.RedissonSpringCacheManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.support.CompositeCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Configuration
@EnableCaching
public class RedisConfig {

    @Value("${spring.application.name:default-app}")
    private String projectName;

    @Value("${spring.redis.host}")
    private String host;

    @Value("${spring.redis.port}")
    private String port;

    @Value("${spring.redis.password:}")
    private String password;

    @Value("${spring.redis.database:0}")
    private int database;

    @Value("${spring.redis.timeout:3000}")
    private int timeout;

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new RedisInternalPrefixSerializer(projectName));
        GenericJackson2JsonRedisSerializer valSerializer = new GenericJackson2JsonRedisSerializer(RedisCodecConfig.createUnifiedObjectMapper());
        template.setValueSerializer(valSerializer);
        template.afterPropertiesSet();
        return template;
    }

    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.setCodec(new JsonJacksonCodec(RedisCodecConfig.createUnifiedObjectMapper()));
        config.useSingleServer()
                .setAddress(String.format("redis://%s:%s", host, port))
                .setDatabase(database)
                .setTimeout(timeout)
                .setPassword(StringUtils.hasText(password) ? password : null)
                .setConnectionMinimumIdleSize(5)
                .setConnectionPoolSize(32);
        return Redisson.create(config);
    }

    @Bean
    @Primary
    public CacheManager cacheManager(RedissonClient redissonClient, RedisConnectionFactory factory) {
        RedisCacheConfiguration redisConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofHours(24))
                .computePrefixWith(name -> projectName + ":" + name + ":")
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new GenericJackson2JsonRedisSerializer(RedisCodecConfig.createUnifiedObjectMapper())));
        List<CacheManager> managers = new ArrayList<>();
        managers.add(RedisCacheManager.builder(factory).cacheDefaults(redisConfig).build());
        managers.add(new RedissonSpringCacheManager(redissonClient));
        CompositeCacheManager composite = new CompositeCacheManager();
        composite.setCacheManagers(managers);
        return composite;
    }
}