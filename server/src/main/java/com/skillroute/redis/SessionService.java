package com.skillroute.redis;

import com.skillroute.constant.RedisConstant;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;

/**
 * 会话状态存 Redis（D2/C4）：登出/禁用即时失效的落地点。
 * key = zxhx:auth:{side}:{jti}，value = userId，TTL 与 JWT 有效期同步；
 * 另维护 zxhx:auth:uid:{side}:{userId} 集合索引，支撑「禁用即失效」批量撤销（04 §2.6）。
 * 频控/锁定/配额/幂等同库不同前缀（RateLimitService/LoginLockService 等）。
 */
@Service
@RequiredArgsConstructor
public class SessionService {

    private final StringRedisTemplate redis;
    private final Duration ttl = Duration.ofHours(2);

    /**
     * 登录成功后建立会话（同步维护 userId→jtis 索引）
     *
     * @param side 端别（student/admin）
     * @param jti 会话 ID（JWT 的 jti 声明）
     * @param userId 用户 ID（会话键值，禁用失效时按用户定位）
     */
    public void create(String side, String jti, long userId) {
        redis.opsForValue().set(key(side, jti), String.valueOf(userId), ttl);
        String indexKey = uidIndexKey(side, userId);
        redis.opsForSet().add(indexKey, jti);
        redis.expire(indexKey, ttl);
    }

    /**
     * 每请求校验：会话是否存在（不存在=已登出或被失效）
     *
     * @param side 端别
     * @param jti 会话 ID
     * @return 会话是否存在（false=已登出或已被失效）
     */
    public boolean exists(String side, String jti) {
        return redis.hasKey(key(side, jti));
    }

    /**
     * 登出：删除会话并移出索引（重复删除幂等）
     *
     * @param side 端别
     * @param jti 会话 ID
     * @param userId 用户 ID（同步移出用户会话索引）
     */
    public void invalidate(String side, String jti, long userId) {
        redis.delete(key(side, jti));
        redis.opsForSet().remove(uidIndexKey(side, userId), jti);
    }

    /**
     * 禁用/删除用户即失效其全部会话（C4/BR-STU-06，04 §2.6）。
     * 返回撤销的会话数；无会话时返回 0。
     *
     * @param side 端别
     * @param userId 用户 ID（按索引批量撤销该用户全部会话）
     * @return 撤销的会话数（无会话返回 0）
     */
    public long invalidateByUser(String side, long userId) {
        String indexKey = uidIndexKey(side, userId);
        Set<String> jtis = redis.opsForSet().members(indexKey);
        long removed = 0;
        if (jtis != null) {
            for (String jti : jtis) {
                if (redis.delete(key(side, jti))) {
                    removed++;
                }
            }
        }
        redis.delete(indexKey);
        return removed;
    }

    private String key(String side, String jti) {
        return RedisConstant.AUTH_SESSION_PREFIX + side + ":" + jti;
    }

    private String uidIndexKey(String side, long userId) {
        return RedisConstant.AUTH_SESSION_UID_PREFIX + side + ":" + userId;
    }
}
