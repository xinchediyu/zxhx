package com.skillroute.infrastructure.redis;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 会话状态存 Redis（D2/C4）：登出/禁用即时失效的落地点。
 * key = zxhx:auth:{side}:{jti}，value = userId，TTL 与 JWT 有效期同步。
 * 频控/锁定/配额/幂等同库不同前缀，属阶段 2 批 1 起逐步落地。
 */
@Service
public class SessionService {

    private static final String PREFIX = "zxhx:auth:";

    private final StringRedisTemplate redis;
    private final Duration ttl;

    public SessionService(StringRedisTemplate redis,
                          @Value("${app.jwt.ttl-hours:2}") int ttlHours) {
        this.redis = redis;
        this.ttl = Duration.ofHours(ttlHours);
    }

    /** 登录成功后建立会话 */
    public void create(String side, String jti, long userId) {
        redis.opsForValue().set(key(side, jti), String.valueOf(userId), ttl);
    }

    /** 每请求校验：会话是否存在（不存在=已登出或被失效） */
    public boolean exists(String side, String jti) {
        return Boolean.TRUE.equals(redis.hasKey(key(side, jti)));
    }

    /** 登出：删除会话（重复删除幂等） */
    public void invalidate(String side, String jti) {
        redis.delete(key(side, jti));
    }

    private String key(String side, String jti) {
        return PREFIX + side + ":" + jti;
    }
}
