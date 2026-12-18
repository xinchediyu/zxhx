package com.skillroute;

import com.skillroute.client.AgentClient;
import com.skillroute.domain.entity.R;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 阶段 1 跑通标准集成冒烟（连真实中间件 192.168.100.128 + 本机 agent）：
 * ① Flyway 迁移成功 ② 登录联调通（种子 BCrypt 实测）③ 内部 REST 共享 token 打通。
 * 运行前置：deploy/.env 有效、MySQL/Redis 可达、agent 已启动（见部署说明）。
 */
@SpringBootTest
@AutoConfigureMockMvc
class SmokeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private AgentClient agentClient;
    @Autowired
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    /** ① Flyway：V1 迁移已成功执行 */
    @Test
    void flywayMigrationApplied() {
        Integer successCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1", Integer.class);
        assertNotNull(successCount);
        assertTrue(successCount >= 1, "flyway_schema_history 应有成功记录");

        Integer tables = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE()", Integer.class);
        assertNotNull(tables);
        assertTrue(tables >= 54, "库表数应 >=54（03 设计 54 表），实际：" + tables);
    }

    /** ② 登录联调：种子 admin/123456 走完整安全链成功签发（BCrypt 哈希实测匹配） */
    @Test
    void seedAdminLoginThroughFullChain() throws Exception {
        var result = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.username").value("admin"))
                .andReturn();

        // 取 token 走本端登出，清理测试会话（保持 Redis 干净）；登出无 body（04 C-A1-03/B-B12-02）
        String body = result.getResponse().getContentAsString();
        String token = objectMapper.readTree(body).path("data").path("token").asText();
        assertFalse(token.isBlank(), "登录响应应含 data.token");
        mockMvc.perform(post("/api/admin/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    /** ③ 内部 REST：AgentClient 带 X-Internal-Token 调 agent health 返回 code=0 */
    @Test
    void agentInternalRest打通() {
        R<Map<String, Object>> result = agentClient.health();
        assertEquals(0, result.getCode(), "agent health 应返回 code=0：" + result.getMessage());
        assertNotNull(result.getData());
    }
}
