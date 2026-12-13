package com.skillroute.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

/**
 * 双端独立 JWT（D2/D3）：签名键同源，端别靠 claim {@code side} 区分，互不通用（04 §2.6）。
 * 会话状态另存 Redis（登出/禁用即时失效，C4），本类只负责签发与验签。
 */
@Component
public class JwtService {

    public static final String SIDE_STUDENT = "student";
    public static final String SIDE_ADMIN = "admin";

    private final SecretKey key;
    private final Duration ttl;

    public JwtService(@Value("${app.jwt.secret:}") String secret,
                      @Value("${app.jwt.ttl-hours:2}") int ttlHours) {
        byte[] secretBytes;
        try {
            secretBytes = secret == null || secret.isBlank() ? new byte[0] : HexFormat.of().parseHex(secret);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "JWT 签名密钥非法（须为偶数长度 hex）：请在 deploy/.env 设置 JWT_SECRET（64 位 hex，见 .env.example）");
        }
        if (secretBytes.length < 32) {
            throw new IllegalStateException(
                    "JWT 签名密钥未配置或过短：请在 deploy/.env 设置 JWT_SECRET（64 位 hex，见 .env.example）");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
        this.ttl = Duration.ofHours(ttlHours);
    }

    /** 签发 token */
    public IssuedToken issue(String side, long userId, String username) {
        String jti = UUID.randomUUID().toString();
        Instant now = Instant.now();
        String token = Jwts.builder()
                .id(jti)
                .subject(String.valueOf(userId))
                .claim("side", side)
                .claim("uname", username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
        return new IssuedToken(token, jti, ttl.toSeconds());
    }

    /**
     * 解析验签。
     *
     * @throws JwtException 过期/篡改/格式非法（调用方转 401 code=10002）
     */
    public ParsedToken parse(String token) {
        Jws<Claims> jws = Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
        Claims claims = jws.getPayload();
        String side = claims.get("side", String.class);
        if (side == null || claims.getSubject() == null || claims.getId() == null) {
            throw new JwtException("token 缺少必要声明");
        }
        return new ParsedToken(claims.getId(), side, Long.parseLong(claims.getSubject()),
                claims.get("uname", String.class));
    }

    /** 有效时长（秒），登录响应 expires_in 用 */
    public long getTtlSeconds() {
        return ttl.toSeconds();
    }

    public record IssuedToken(String token, String jti, long expiresInSeconds) {
    }

    public record ParsedToken(String jti, String side, long userId, String username) {
    }
}
