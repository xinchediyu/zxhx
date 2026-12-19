package com.skillroute.security;

import com.skillroute.properties.JwtProperties;
import com.skillroute.utils.JwtUtil;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;

/**
 * 双端独立 JWT（D2/D3）Spring 侧装配：读取配置（app.jwt.* / JwtProperties）、
 * 校验签名密钥，签发与解析委托 utils/JwtUtil。
 * 签名键同源，端别靠 claim {@code side} 区分，互不可用（04 §2.6）。
 * 会话状态另存 Redis（登出/禁用即时失效，C4），本类只负责签发与验签入口。
 * 注意：key/ttl 须在构造体内由注入的属性初始化（字段初始化器先于构造体执行，直接引用会编译失败）。
 */
@Component
public class JwtService {

    /** 学员端 side 取值（C 端 token 签发源，04 §2.6） */
    public static final String SIDE_STUDENT = "student";

    /** 后台端 side 取值（B 端 token 签发源，04 §2.6） */
    public static final String SIDE_ADMIN = "admin";

    /** HMAC-SHA 签名密钥（由 JwtProperties.secret 十六进制装配） */
    private final SecretKey key;

    /** token 有效时长（由 JwtProperties.ttlHours 决定，登录响应 expires_in 同源） */
    private final Duration ttl;

    /**
     * 装配 JWT 服务：由注入的 JwtProperties 初始化密钥与时长。
     *
     * @param jwtProperties app.jwt.* 配置组（secret / ttl-hours）
     */
    public JwtService(JwtProperties jwtProperties) {
        this.key = JwtUtil.keyFromHex(jwtProperties.getSecret());
        this.ttl = Duration.ofHours(jwtProperties.getTtlHours());
    }

    /**
     * 签发 token（委托 JwtUtil.issue）。
     *
     * @param side     端别（SIDE_STUDENT / SIDE_ADMIN），决定 token 可访问的接口范围
     * @param userId   用户 ID（写入 subject）
     * @param username 用户名（写入 uname claim，日志排查用）
     * @return 签发结果（token、jti 会话键、有效时长秒数）
     */
    public JwtUtil.IssuedToken issue(String side, long userId, String username) {
        return JwtUtil.issue(key, ttl, side, userId, username);
    }

    /**
     * 解析验签（委托 JwtUtil.parse）。
     *
     * @param token 待解析的 Bearer token
     * @return 解析结果（jti / side / userId / username）
     * @throws JwtException 过期/篡改/格式非法（调用方转 401 code=10002）
     */
    public JwtUtil.ParsedToken parse(String token) {
        return JwtUtil.parse(key, token);
    }

    /**
     * 有效时长（秒），登录响应 expires_in 用。
     *
     * @return TTL 秒数
     */
    public long getTtlSeconds() {
        return ttl.toSeconds();
    }
}