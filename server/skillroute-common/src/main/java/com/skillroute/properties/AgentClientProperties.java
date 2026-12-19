package com.skillroute.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 智能体服务客户端配置组（前缀 app.agent，值来自 deploy/.env，经 DotEnvEnvironmentPostProcessor 加载）。
 * 供 client/AgentClient 构造 RestClient（内部 REST，D15 X-Internal-Token）。
 */
@Component
@ConfigurationProperties(prefix = "app.agent")
@Data
public class AgentClientProperties {

    /** 智能体服务基地址（如 http://localhost:8000） */
    private String baseUrl;

    /** 内部共享密钥 X-Internal-Token（主↔智能体同源，仅 Compose 内网） */
    private String internalToken;

    /** 连接超时（毫秒），默认 3000 */
    private long connectTimeoutMs;

    /** 读取超时（毫秒），默认 30000（AI 生成可能较长） */
    private long readTimeoutMs;
}
