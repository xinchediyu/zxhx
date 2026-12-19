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
 * 接口频控（04 §2.6，X2）：固定窗口 INCR+EXPIRE，IP+账号双维度。
 * 超限 429 code=30006，提示不暴露阈值（api-rules 5.3）。
 */
@Service
@RequiredArgsConstructor
public class RateLimitManager {

    private final StringRedisTemplate redis;

    /**
     * 计数并校验限额；超限抛 429 30006。
     * 首次 INCR 设置窗口过期，窗口内计数累加（超限后计数继续增长，窗口结束自动恢复）。
     *
     * @param dimension 频控维度键（完整键 zxhx:rate:{dimension}，分段见 RedisConstant）
     * @param limit 窗口内允许的最大请求数
     * @param window 固定窗口时长（首次 INCR 时设置过期）
     */
    public void check(String dimension, int limit, Duration window) {
        String key = RedisConstant.RATE_LIMIT_PREFIX + dimension;
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redis.expire(key, window);
        }
        if (count != null && count > limit) {
            throw new BizException(ErrorCode.TOO_FREQUENT, HttpStatus.TOO_MANY_REQUESTS,
                    "操作过于频繁，请稍后再试");
        }
    }
}
