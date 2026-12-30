package com.skillroute.redis;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillroute.constant.RedisConstant;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import com.skillroute.constant.BiliMessageConstant;
import com.skillroute.exception.ResourceNotFoundException;
import com.skillroute.exception.SystemException;

/**
 * B 站导入预检批次暂存（B-B2-05/06 设计口径：Redis 30 分钟 + batch_id，解析文件即删 D16）。
 */
@Component
@RequiredArgsConstructor
public class BilibiliImportBatchManager {

    /** 预检结果存活时长（04 设计口径 30 分钟） */
    private static final Duration TTL = Duration.ofMinutes(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 保存预检批次（batch_id 为生成的 UUID）
     *
     * @param payload 预检结果载荷（items 含待写入行）
     * @return batch_id（commit 用）
     */
    public String save(Object payload) {
        String batchId = java.util.UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(
                RedisConstant.IMPORT_BATCH_BILI_PREFIX + batchId, toJson(payload), TTL);
        return batchId;
    }

    /**
     * 读取预检批次（不存在或过期抛 404 code=30001）
     *
     * @param batchId 批次 ID
     * @param type 载荷类型
     * @return 预检结果载荷
     */
    public <T> T load(String batchId, Class<T> type) {
        String json = redisTemplate.opsForValue().get(
                RedisConstant.IMPORT_BATCH_BILI_PREFIX + batchId);
        if (json == null) {
            throw new ResourceNotFoundException(BiliMessageConstant.IMPORT_BATCH_EXPIRED);
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new SystemException(BiliMessageConstant.IMPORT_BATCH_CORRUPT);
        }
    }

    /**
     * 预检载荷结构（B-B2-05 响应的持久化子集，commit 按此落库）
     *
     * @param items 待写入行（row_no/bv_code/title）
     */
    public record BatchPayload(List<BatchItem> items) {

        /**
         * 单行写入数据
         *
         * @param rowNo Excel 行号
         * @param bvCode BV 号
         * @param title 手填名称（空则拉元数据）
         */
        public record BatchItem(int rowNo, String bvCode, String title) {
        }
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new SystemException(BiliMessageConstant.IMPORT_BATCH_SERIALIZE_FAILED);
        }
    }
}
