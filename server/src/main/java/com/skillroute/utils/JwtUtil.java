package com.skillroute.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

/**
 * JWT 签发与解析工具（纯静态、无 Spring 依赖；D2/D3 双端独立 JWT）。
 * 签名键同源，端别靠 claim {@code side} 区分，互不通用（04 §2.6）；
 * 密钥装配与配置校验见 security/JwtService（本类只负责 token 本身的生成与验签）。
 */
public final class JwtUtil {

    private JwtUtil() {
    }

    /** 签发结果：token + jti（会话关联键）+ 有效时长秒数 */
    public record IssuedToken(String token, String jti, long expiresInSeconds) {
    }

    /** 解析结果：jti / 端别 side / 用户 id / 用户名 */
    public record ParsedToken(String jti, String side, long userId, String username) {
    }

    /**
     * 由 hex 签名密钥装配 HMAC-SHA 密钥。
     *
     * @throws IllegalStateException 未配置 / 非法 hex / 长度不足 32 字节（提示走 deploy/.env 设置 JWT_SECRET）
     */
    public static SecretKey keyFromHex(String secret) {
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
        return Keys.hmacShaKeyFor(secretBytes);
    }

    /** 签发 token（jti=UUID、subject=userId、side/uname 为业务 claim） */
    public static IssuedToken issue(SecretKey key, Duration ttl, String side, long userId, String username) {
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
     * @throws JwtException 过期/篡改/格式非法/缺少必要声明（调用方转 401 code=10002）
     */
    public static ParsedToken parse(SecretKey key, String token) {
        Jws<Claims> jws = Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
        Claims claims = jws.getPayload();
        String side = claims.get("side", String.class);
        if (side == null || claims.getSubject() == null || claims.getId() == null) {
            throw new JwtException("token 缺少必要声明");
        }
        return new ParsedToken(claims.getId(), side, Long.parseLong(claims.getSubject()),
                claims.get("uname", String.class));
    }
}
