package com.skillroute.client;

import com.skillroute.domain.entity.R;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 启动时探测智能体服务连通性（仅日志，不阻断启动——agent 未起时 server 照常可用）。
 */
@Component
public class AgentStartupPing implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AgentStartupPing.class);

    private final AgentClient agentClient;

    public AgentStartupPing(AgentClient agentClient) {
        this.agentClient = agentClient;
    }

    /** 启动后探活智能体服务：连通记 info，异常记 warn（不阻断主服务启动） */
    @Override
    public void run(ApplicationArguments args) {
        try {
            R<Map<String, Object>> result = agentClient.health();
            if (result.getCode() == 0) {
                log.info("智能体服务连通：{}", result.getData());
            } else {
                log.warn("智能体服务响应异常：code={} message={}", result.getCode(), result.getMessage());
            }
        } catch (Exception e) {
            log.warn("智能体服务暂不可达（{}）——不阻断启动，联调前请先启动 agent", e.getMessage());
        }
    }
}
