package com.skillroute.redis;

import com.skillroute.constant.RedisConstant;
import com.skillroute.properties.AuthRateLimiterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 登录/注册频控组合（04 §2.6 IP+账号双维度，Q1 拍板阈值）。
 * 阈值与维度前缀经 app.security.rate.* 配置（AuthRateLimiterProperties，
 * 默认：10 分钟窗口 IP+账号 10 次、单 IP 30 次）；键分段见 RedisConstant。
 */
@Component
@RequiredArgsConstructor
public class AuthRateLimiter {

    private final AuthRateLimiterProperties rateLimiterProperties;
    private final RateLimitManager rateLimitManager;

    /**
     * IP+账号双维度校验，超限抛 429 30006。
     * 属性在方法内读取（@ConfigurationProperties 绑定发生在构造之后，字段初始化器取值会早于绑定）。
     */
    public void check(String side, String ip, String username) {
        Duration window = Duration.ofMinutes(rateLimiterProperties.getWindowMinutes());
        rateLimitManager.check(
                rateLimiterProperties.getDim() + RedisConstant.RATE_DIM_IP_ACCT + side + ":" + ip + ":" + username,
                rateLimiterProperties.getIpAcct(), window);
        rateLimitManager.check(
                rateLimiterProperties.getDim() + RedisConstant.RATE_DIM_IP + side + ":" + ip,
                rateLimiterProperties.getIp(), window);
    }
}
