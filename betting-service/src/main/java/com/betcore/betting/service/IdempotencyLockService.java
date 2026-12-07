package com.betcore.betting.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Component
public class IdempotencyLockService {
    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end", Long.class);
    private final StringRedisTemplate redisTemplate;

    public IdempotencyLockService(StringRedisTemplate redisTemplate) { this.redisTemplate = redisTemplate; }

    public boolean acquire(UUID userId, String key, String token) {
        String redisKey = redisKey(userId, key);
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(redisKey, token, Duration.ofMinutes(2)));
    }

    public void release(UUID userId, String key, String token) {
        redisTemplate.execute(RELEASE_SCRIPT, List.of(redisKey(userId, key)), token);
    }

    private String redisKey(UUID userId, String key) { return "bet:idempotency:" + userId + ":" + key; }
}
