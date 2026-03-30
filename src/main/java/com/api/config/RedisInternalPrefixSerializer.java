package com.api.config;

import org.springframework.data.redis.serializer.StringRedisSerializer;

public class RedisInternalPrefixSerializer extends StringRedisSerializer {

    private final String prefix;

    public RedisInternalPrefixSerializer(String projectName) {
        this.prefix = projectName + ":";
    }

    @Override
    public byte[] serialize(String string) {
        if (string == null || string.startsWith(prefix)) {
            return super.serialize(string);
        }
        return super.serialize(prefix + string);
    }
}