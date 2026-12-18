package com.skillroute;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 阶段 2 批 1 集成测试（连真实 MySQL/Redis @192.168.100.128）：
 * X2 锁定/频控/门禁/RBAC + A1 注册改密 + B12 用户/角色/菜单 CRUD。
 * 频控维度前缀 dim=it 隔离生产键；测试数据以 it_ 前缀创建并在 AfterAll 清理。
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.security.rate.dim=it",
        "app.security.rate.window-minutes=10",
        "app.security.rate.ip-acct=50",
        "app.security.rate.ip=500"
})
class Batch1IntegrationTest {

    private static final String ADMIN = "admin";
    private static final String PWD = "123456";
    private static final long NOW = System.nanoTime();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private StringRedisTemplate redis;

    @AfterAll
    static void cleanup() {
        // 由实例字段不可用，清理统一走静态回调占位（实际清理在各测试内联执行）
    }

    // ---------- A1 注册 / 登录 / 改密 ----------

    @Test
    void registerLoginChangePasswordFlow() throws Exception {
        String username = "it_stu_" + NOW;
        // 注册：201 + 注册即登录
        MvcResult reg = mockMvc.perform(post("/api/student/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"Passw0rd!\""
                                + ",\"agreed\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.student.username").value(username))
                .andReturn();
        String token = read(reg, "data.token");
        assertNotNull(token);

        // 唯一冲突 409 30003
        mockMvc.perform(post("/api/student/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"Passw0rd!\""
                                + ",\"agreed\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30003));

        // 未勾选协议 400 20001 指向 agreed
        mockMvc.perform(post("/api/student/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"it_stu_x_" + NOW + "\",\"password\":\"Passw0rd!\""
                                + ",\"agreed\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20001))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("agreed"));

        // 改密：原密码错 10007 指向 old_password；成功后新密码可登录（会话保持）
        mockMvc.perform(put("/api/student/profile/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"old_password\":\"wrong-old\",\"new_password\":\"NewPass123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10007))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("old_password"));

        mockMvc.perform(put("/api/student/profile/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"old_password\":\"Passw0rd!\",\"new_password\":\"NewPass123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        // 改密后当前会话仍有效（Q-C 拍板）
        mockMvc.perform(get("/api/student/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(username));

        // 新密码登录成功
        mockMvc.perform(post("/api/student/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"NewPass123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        jdbcTemplate.update("DELETE FROM student WHERE username LIKE 'it_stu_%'");
    }

    // ---------- X2：锁定 + 频控 ----------

    @Test
    void lockoutAfterFiveFailsThenRateLimit() throws Exception {
        String lockUser = "it_lock_" + NOW;
        // 连错 5 次 → 第 6 次 423 10004
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/admin/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + lockUser + "\",\"password\":\"bad\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(10003));
        }
        mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + lockUser + "\",\"password\":\"bad\"}"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value(10004));

        // 频控：同账号第 51 次请求（阈值 50）→ 429 30006（频控在锁定检查之前）
        String rateUser = "it_rate_" + NOW;
        for (int i = 1; i <= 50; i++) {
            MvcResult r = mockMvc.perform(post("/api/admin/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + rateUser + "\",\"password\":\"bad\"}"))
                    .andReturn();
            int sc = r.getResponse().getStatus();
            assertTrue(sc == 401 || sc == 423, "第 " + i + " 次应为 401/423，实际 " + sc);
        }
        mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + rateUser + "\",\"password\":\"bad\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(30006))
                .andExpect(jsonPath("$.message").value("操作过于频繁，请稍后再试"));

        // 清理锁定/频控键（防影响复跑与他人）
        Set<String> keys = redis.keys("zxhx:lock:admin:it_*");
        if (keys != null) {
            redis.delete(keys);
        }
        keys = redis.keys("zxhx:fail:admin:it_*");
        if (keys != null) {
            redis.delete(keys);
        }
        keys = redis.keys("zxhx:rate:it:*");
        if (keys != null) {
            redis.delete(keys);
        }
    }

    // ---------- B12 用户 CRUD + 首登门禁 + RBAC + 幂等 ----------

    @Test
    void adminUserCrudGateRbacIdempotencyFlow() throws Exception {
        String adminToken = login(ADMIN, PWD);
        String username = "it_user_" + NOW;

        // 新增用户（初始 123456 + 强制改密）
        MvcResult create = mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"nickname\":\"批1测试用户\""
                                + ",\"role_ids\":[1]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.must_change_password").value(true))
                .andReturn();
        long userId = read(create, "data.id").isEmpty() ? -1 : Long.parseLong(read(create, "data.id"));

        // 首登门禁：新用户未改密 → 写操作 403 10005；改密接口放行
        String userToken = login(username, PWD);
        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"x_" + NOW + "\",\"nickname\":\"x\",\"role_ids\":[1]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10005));
        mockMvc.perform(put("/api/admin/auth/password")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"old_password\":\"" + PWD + "\",\"new_password\":\"NewBatch1Pwd\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        // 门禁解除后可写（该用户有超管角色 user:update）
        mockMvc.perform(put("/api/admin/users/" + userId)
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"批1测试用户改\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("批1测试用户改"));

        // 列表筛选命中
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("keyword", username))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.list[0].username").value(username))
                .andExpect(jsonPath("$.data.list[0].roles[0].role_code").value("super_admin"));

        // RBAC：改绑审核员（无 user:update）后本人写操作 403 40001
        mockMvc.perform(put("/api/admin/users/" + userId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role_ids\":[3]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0].role_code").value("reviewer"));
        mockMvc.perform(put("/api/admin/users/" + userId)
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"越权尝试\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40001));

        // 重置密码（幂等键）→ 用户可再用 123456 登录
        String idemKey = "it-idem-" + NOW;
        mockMvc.perform(post("/api/admin/users/" + userId + "/password/reset")
                        .header("Authorization", "Bearer " + adminToken)
                        .header("Idempotency-Key", idemKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        // 同 key 重复请求返回首次结果（不报错）
        mockMvc.perform(post("/api/admin/users/" + userId + "/password/reset")
                        .header("Authorization", "Bearer " + adminToken)
                        .header("Idempotency-Key", idemKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PWD + "\"}"))
                .andExpect(status().isOk());

        // 删除（confirm 校验 + 防自删/超管拦截口径由单测面覆盖，此处走正常删除）
        mockMvc.perform(delete("/api/admin/users/" + userId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20001));
        mockMvc.perform(delete("/api/admin/users/" + userId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        // 恢复（幂等）→ 再删清理
        mockMvc.perform(post("/api/admin/users/" + userId + "/restore")
                        .header("Authorization", "Bearer " + adminToken)
                        .header("Idempotency-Key", idemKey + "-r"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleted").value(0));
        mockMvc.perform(delete("/api/admin/users/" + userId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());

        // 操作日志留痕（Q4）
        Integer logCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_oper_log WHERE action='user_create' AND request_params LIKE ?",
                Integer.class, "%" + username + "%");
        assertNotNull(logCount);
        assertTrue(logCount >= 1, "应有 user_create 操作日志");

        // 清理测试用户行
        jdbcTemplate.update("DELETE FROM sys_user_role WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM sys_user WHERE id = ?", userId);
        // 清理该用户上下文缓存
        redis.delete("zxhx:adminctx:" + userId);
    }

    // ---------- RBAC：无权限码 40001（审核员） ----------

    @Test
    void reviewerWithoutUserCreateGets40001() throws Exception {
        String reviewerToken = login("reviewer", PWD);
        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"it_noperm_" + NOW + "\",\"nickname\":\"x\",\"role_ids\":[3]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40001));
        // 查询接口按菜单可见性放行（登录即可查）
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + reviewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    // ---------- B12 角色 + 菜单 ----------

    @Test
    void roleAndMenuCrudFlow() throws Exception {
        String adminToken = login(ADMIN, PWD);

        // 菜单树
        MvcResult tree = mockMvc.perform(get("/api/admin/menus")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode roots = objectMapper.readTree(tree.getResponse().getContentAsString()).path("data");
        assertTrue(roots.isArray() && roots.size() >= 5, "菜单树根节点应 >=5（种子 5 目录）");
        assertTrue(roots.get(0).path("children").isArray(), "根节点应含 children");

        // 菜单新增 → 权限码重复 409 → 修改 → 有子禁删 → 删子再删父
        String permCode = "it:perm:" + NOW;
        MvcResult menuCreate = mockMvc.perform(post("/api/admin/menus")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parent_id\":0,\"menu_name\":\"it测试目录\",\"menu_type\":\"directory\""
                                + ",\"permission_code\":null}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        long dirId = Long.parseLong(read(menuCreate, "data.id"));

        MvcResult btnCreate = mockMvc.perform(post("/api/admin/menus")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parent_id\":" + dirId + ",\"menu_name\":\"it测试按钮\""
                                + ",\"menu_type\":\"button\",\"permission_code\":\"" + permCode + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long btnId = Long.parseLong(read(btnCreate, "data.id"));

        mockMvc.perform(post("/api/admin/menus")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parent_id\":" + dirId + ",\"menu_name\":\"重复权限码\""
                                + ",\"menu_type\":\"button\",\"permission_code\":\"" + permCode + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30003));

        mockMvc.perform(put("/api/admin/menus/" + dirId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menu_name\":\"it测试目录改\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.menu_name").value("it测试目录改"));

        mockMvc.perform(delete("/api/admin/menus/" + dirId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30004));
        mockMvc.perform(delete("/api/admin/menus/" + btnId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/menus/" + dirId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());

        // 角色：新增 → 重复编码 409 → 菜单分配 → 删除
        String roleCode = "it_role_" + NOW;
        MvcResult roleCreate = mockMvc.perform(post("/api/admin/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role_code\":\"" + roleCode + "\",\"role_name\":\"it测试角色\""
                                + ",\"data_scope\":\"own\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.menu_count").value(0))
                .andReturn();
        long roleId = Long.parseLong(read(roleCreate, "data.id"));

        mockMvc.perform(post("/api/admin/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role_code\":\"" + roleCode + "\",\"role_name\":\"重复\""
                                + ",\"data_scope\":\"all\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30003));

        mockMvc.perform(put("/api/admin/roles/" + roleId + "/menus")
                        .header("Authorization", "Bearer " + adminToken)
                        .header("Idempotency-Key", "it-role-menus-" + NOW)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menu_ids\":[101,102]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role_id").value(roleId))
                .andExpect(jsonPath("$.data.menu_count").value(2));

        mockMvc.perform(get("/api/admin/roles")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(delete("/api/admin/roles/" + roleId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());

        // 清理
        jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = ?", roleId);
        jdbcTemplate.update("DELETE FROM sys_role WHERE id = ?", roleId);
        jdbcTemplate.update("DELETE FROM sys_menu WHERE id IN (?, ?)", dirId, btnId);
    }

    // ---------- 工具 ----------

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String token = read(result, "data.token");
        assertNotNull(token, "登录应返回 token");
        return token;
    }

    private String read(MvcResult result, String jsonPath) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode cursor = node;
        for (String part : jsonPath.split("\\.")) {
            cursor = cursor.path(part);
        }
        return cursor.asText("");
    }
}
