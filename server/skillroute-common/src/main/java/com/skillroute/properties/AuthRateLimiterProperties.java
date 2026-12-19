package com.skillroute.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 登录/注册频控配置组（前缀 app.security.rate，Q1 拍板阈值）。
 * 消费方 redis/AuthRateLimiter；阈值不对外暴露（429 提示不含具体数值，04 §2.6）。
 */
@Component
@ConfigurationProperties(prefix = "app.security.rate")
@Data
public class AuthRateLimiterProperties {
    /** 频控键维度前缀（隔离测试/环境用），默认 auth */
    private String dim = "auth";
    /** 固定窗口时长（分钟），默认 10（Q1 拍板） */
    private int windowMinutes = 10;
    /** IP+账号双维度限额（次/窗口），默认 10（Q1 拍板，不对外暴露） */
    private int ipAcct = 10;
    /** 单 IP 限额（次/窗口），默认 30（Q1 拍板，不对外暴露） */
    private int ip = 30;
}
