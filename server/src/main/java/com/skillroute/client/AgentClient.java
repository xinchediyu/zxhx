package com.skillroute.client;

import com.skillroute.domain.entity.R;
import com.skillroute.properties.AgentClientProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

/**
 * AI 客户端（02 §3.3）：统一调用智能体服务，带 X-Internal-Token（D15），
 * 超时可配（AgentClientProperties / app.agent.*）；只做传输与元数据采集，不实现任何 AI 生成逻辑。
 * 生成端点（X-INT-01~09）随阶段 2 各批次补充；骨架仅 health 探测打通内部 REST。
 */
@Component
public class AgentClient {

    private static final Logger log = LoggerFactory.getLogger(AgentClient.class);

    private final RestClient rest;

    /** 构造器注入（属性 bean 完成 @ConfigurationProperties 绑定后才会注入，字段注入会晚于构造执行） */
    public AgentClient(AgentClientProperties agentClientProperties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(agentClientProperties.getConnectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(agentClientProperties.getReadTimeoutMs()));
        this.rest = RestClient.builder()
                .baseUrl(agentClientProperties.getBaseUrl())
                .defaultHeader("X-Internal-Token", agentClientProperties.getInternalToken())
                .requestFactory(factory)
                .build();
    }

    /**
     * 内部 REST 健康探测（联调用；非 04 §5.2 业务端点）。
     *
     * @throws org.springframework.web.client.ResourceAccessException agent 不可达/超时（50002 口径）
     */
    public R<Map<String, Object>> health() {
        return rest.get()
                .uri("/api/internal/v1/health")
                .retrieve()
                .body(new ParameterizedTypeReference<R<Map<String, Object>>>() {
                });
    }
}
