package com.skillroute.redis;

import com.skillroute.constant.RedisConstant;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 定时失效检测通知（2026-12-28）：job 检测完写入失效数，管理端进入时读取即清（一次性轻提示）。
 */
@Component
@RequiredArgsConstructor
public class RecheckNoticeManager {

    private static final Duration TTL = Duration.ofHours(24);

    private final StringRedisTemplate redis;

    /**
     * 写入/清除通知（定时任务检测完调用）：失效数 >0 写入（TTL 24h），=0 清除昨日通知防误报
     * @param invalidCount 本次检测的失效视频数
     */
    public void save(long invalidCount) {
        if (invalidCount > 0) {
            redis.opsForValue().set(RedisConstant.NOTICE_BILI_RECHECK,
                    String.valueOf(invalidCount), TTL);
        } else {
            redis.delete(RedisConstant.NOTICE_BILI_RECHECK);
        }
    }

    /**
     * 读后即清：有未读通知返回失效数并同时清除，无通知返回 0
     * @return 失效视频数（无通知=0）
     */
    public long consume() {
        String value = redis.opsForValue().getAndDelete(RedisConstant.NOTICE_BILI_RECHECK);
        if (value == null || value.isBlank()) {
            return 0L;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
