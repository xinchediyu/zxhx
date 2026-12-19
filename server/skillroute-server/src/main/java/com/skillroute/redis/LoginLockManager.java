package com.skillroute.redis;

import com.skillroute.constant.RedisConstant;

import com.skillroute.exception.BizException;
import com.skillroute.constant.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 登录失败锁定（04 §2.6，X2）：双端同规则——连错 5 次锁 5 分钟（423 10004），成功清零。
 * key：zxhx:lock:{side}:{username} 锁定标记；zxhx:fail:{side}:{username} 窗口内失败计数。
 */
@Service
@RequiredArgsConstructor
public class LoginLockManager {

    private static final int MAX_FAIL = 5;
    private static final Duration LOCK_TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redis;

    /**
     * 登录前检查：锁定中抛 423 10004（提示剩余分钟数）
     *
     * @param side 端别（student/admin，锁定键按端隔离）
     * @param username 登录账号（锁定键按账号隔离）
     */
    public void checkLocked(String side, String username) {
        String lockKey = RedisConstant.LOGIN_LOCK_PREFIX + side + ":" + username;
        Long ttl = redis.getExpire(lockKey);
        if (ttl != null && ttl > 0) {
            long minutes = (ttl + 59) / 60; // 向上取整，至少提示 1 分钟
            throw new BizException(ErrorCode.ACCOUNT_LOCKED, HttpStatus.LOCKED,
                    "账号已锁定，请 " + minutes + " 分钟后重试");
        }
    }

    /**
     * 登录失败计数：满 5 次置锁 5 分钟并清零计数
     *
     * @param side 端别
     * @param username 登录账号（失败计数键组成）
     */
    public void recordFailure(String side, String username) {
        String failKey = RedisConstant.LOGIN_FAIL_PREFIX + side + ":" + username;
        Long count = redis.opsForValue().increment(failKey);
        if (count != null && count == 1L) {
            redis.expire(failKey, LOCK_TTL);
        }
        if (count != null && count >= MAX_FAIL) {
            redis.opsForValue().set(RedisConstant.LOGIN_LOCK_PREFIX + side + ":" + username, "1", LOCK_TTL);
            redis.delete(failKey);
        }
    }

    /**
     * 登录成功清零（失败计数与锁定标记一并清除）
     *
     * @param side 端别
     * @param username 登录账号（清除该账号的锁定标记与失败计数）
     */
    public void reset(String side, String username) {
        redis.delete(RedisConstant.LOGIN_LOCK_PREFIX + side + ":" + username);
        redis.delete(RedisConstant.LOGIN_FAIL_PREFIX + side + ":" + username);
    }
}
