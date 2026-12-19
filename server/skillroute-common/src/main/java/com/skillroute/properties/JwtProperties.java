package com.skillroute.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置组（前缀 app.jwt，值来自 deploy/.env，经 DotEnvEnvironmentPostProcessor 加载）。
 * 密钥装配与校验见 utils/JwtService → JwtUtil.keyFromHex。
 */
@Component
@ConfigurationProperties(prefix = "app.jwt")
@Data
public class JwtProperties {

    /** HMAC-SHA 签名密钥（64 位十六进制，对应 32 字节；缺失或过短启动即失败） */
    private String secret;

    /** token 有效时长（小时），默认 2；与 Redis 会话 TTL 同步 */
    private int ttlHours = 2;
}