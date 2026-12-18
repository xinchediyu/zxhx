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
 * 幂等防重票据（04 §2.7，D9）：Idempotency-Key + Redis SETNX。
 * 同 key 同载荷 → 跳过重复执行（返回首次结果口径，本批接口响应可重算等价）；
 * 同 key 不同载荷 → 409 30009。TTL 5 分钟覆盖操作窗口。
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private static final Duration TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redis;

    /**
     * 占取幂等票据（04 §2.7 / D9）：SETNX 首票执行；同 key 同载荷跳过重复执行
     * @return true=首次执行（占票成功）；false=同 key 同载荷重复请求（跳过执行直接返回结果）
     * @throws BizException 409 30009 同 key 不同载荷
     */
    public boolean tryAcquire(String bizPath, String idempotencyKey, String payload) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return true; // 未带票据按普通请求执行（前端关键写操作应携带）
        }
        String key = RedisConstant.IDEMPOTENCY_PREFIX + bizPath + ":" + idempotencyKey;
        Boolean acquired = redis.opsForValue().setIfAbsent(key, payload, TTL);
        if (Boolean.TRUE.equals(acquired)) {
            return true;
        }
        String existing = redis.opsForValue().get(key);
        if (payload.equals(existing)) {
            return false;
        }
        throw new BizException(ErrorCode.IDEMPOTENCY_CONFLICT, HttpStatus.CONFLICT, "请求票据冲突，请刷新后重试");
    }
}
