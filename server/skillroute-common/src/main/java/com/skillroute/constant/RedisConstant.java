package com.skillroute.constant;

/**
 * Redis key 常量统一出口（04 §2.6 X2 基础设施）。
 * 命名空间统一 {@code zxhx:} 前缀，同库不同前缀隔离五类数据：会话 / 锁定 / 频控 / 上下文缓存 / 幂等票据。
 * 键中的动态段（side、userId、jti、username 等）由各服务拼接，此处只固化前缀与分段字面量；
 * TTL 策略随各服务（与 JWT 同步 / 5 分钟窗口 / 1 小时缓存），不在本类重复定义。
 */
public interface RedisConstant {

    // ---- 会话（SessionManager，D2/C4：登出/禁用即时失效） ----

    /** 会话键：{@code zxhx:auth:{side}:{jti}} → value=userId，TTL 与 JWT 有效期同步 */
    String AUTH_SESSION_PREFIX = "zxhx:auth:";

    /** 会话用户索引：{@code zxhx:auth:uid:{side}:{userId}} → Set&lt;jti&gt;，支撑「禁用即失效」批量撤销（04 §2.6） */
    String AUTH_SESSION_UID_PREFIX = "zxhx:auth:uid:";

    // ---- 登录失败锁定（LoginLockManager，双端同规则：连错 5 次锁 5 分钟） ----

    /** 锁定标记：{@code zxhx:lock:{side}:{username}} → "1"，命中即 423 code=10004 */
    String LOGIN_LOCK_PREFIX = "zxhx:lock:";

    /** 失败计数：{@code zxhx:fail:{side}:{username}} → 次数，窗口内累计满 5 次转锁定，登录成功清零 */
    String LOGIN_FAIL_PREFIX = "zxhx:fail:";

    // ---- 接口频控（RateLimitManager + AuthRateLimiter，429 code=30006，阈值不外露） ----

    /** 频控计数键前缀：{@code zxhx:rate:{dimension}} → INCR 固定窗口计数 */
    String RATE_LIMIT_PREFIX = "zxhx:rate:";

    /** 频控维度分段（IP+账号）：完整键 {@code zxhx:rate:{dim}:ipacct:{side}:{ip}:{username}} */
    String RATE_DIM_IP_ACCT = ":ipacct:";

    /** 频控维度分段（单 IP）：完整键 {@code zxhx:rate:{dim}:ip:{side}:{ip}} */
    String RATE_DIM_IP = ":ip:";

    // ---- 后台用户上下文缓存（AdminContextCacheManager，Q2 拍板） ----

    /** 上下文键：{@code zxhx:adminctx:{userId}} → {must_change_password, permission_codes}，TTL 1 小时，miss 回源查库 */
    String ADMIN_CONTEXT_PREFIX = "zxhx:adminctx:";

    // ---- 幂等票据（IdempotencyManager，04 §2.7 / D9） ----

    /** 幂等键：{@code zxhx:idem:{bizPath}:{Idempotency-Key}} → 首次载荷，TTL 5 分钟；同 key 异载荷 → 409 30009 */
    String IDEMPOTENCY_PREFIX = "zxhx:idem:";

    // ---- 导入预检批次（BilibiliImportBatchManager，B-B2-05/06 设计口径） ----

    /** 导入批次键：{@code zxhx:import:bili:{batchId}} → 预检结果 JSON，TTL 30 分钟，commit 按批次落库 */
    String IMPORT_BATCH_BILI_PREFIX = "zxhx:import:bili:";

    // ---- 定时失效检测通知（BilibiliRecheckJob → 管理端进入轻提示，2026-12-28） ----

    /** 检测通知键：{@code zxhx:notice:bili:recheck} → value=失效视频数，TTL 24h；管理端读取即清 */
    String NOTICE_BILI_RECHECK = "zxhx:notice:bili:recheck";
}
