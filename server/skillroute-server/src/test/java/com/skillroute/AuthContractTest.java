package com.skillroute;

import com.skillroute.enums.EnableStatus;
import com.skillroute.config.JacksonConfig;
import com.skillroute.config.SecurityConfig;
import com.skillroute.properties.JwtProperties;
import com.skillroute.controller.admin.AdminAuthController;
import com.skillroute.controller.student.StudentAuthController;
import com.skillroute.controller.student.StudentProfileController;
import com.skillroute.redis.AdminContextCacheManager;
import com.skillroute.redis.SessionManager;
import com.skillroute.security.JwtService;
import com.skillroute.utils.JwtUtil;
import com.skillroute.service.AdminAuthService;
import com.skillroute.service.StudentAuthService;
import com.skillroute.domain.vo.AdminLoginVo;
import com.skillroute.domain.vo.StudentLoginVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.skillroute.domain.vo.AdminLoginVo;
import com.skillroute.domain.vo.AdminUserBriefVo;
import com.skillroute.domain.vo.StudentBriefVo;
import com.skillroute.domain.vo.StudentLoginVo;

/**
 * 登录线契约冒烟（04 §2.1/2.2/2.6）：
 * 统一响应结构、参数校验 fieldErrors、未登录 10001、坏 token 10002、双端串用 10002。
 */
@WebMvcTest(controllers = {
        StudentAuthController.class,
        StudentProfileController.class,
        AdminAuthController.class})
@Import({SecurityConfig.class, JacksonConfig.class, JwtService.class, JwtProperties.class})
@TestPropertySource(properties = {
        "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
        "app.jwt.ttl-hours=2"
})
class AuthContractTest {

    @MockBean
    private StudentAuthService studentAuthService;
    @MockBean
    private AdminAuthService adminAuthService;
    @MockBean
    private SessionManager sessionManager;
    /** MustChangePasswordFilter 依赖；默认无首登改密、无权限码（RBAC 门禁由集成测试覆盖） */
    @MockBean
    private AdminContextCacheManager adminContextCacheService;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void stubAdminContext() {
        when(adminContextCacheService.get(anyLong()))
                .thenReturn(new AdminContextCacheManager.AdminContext(false, Set.of()));
    }

    /** 04 §2.4-3：校验失败 400 / 20001 + fieldErrors 逐字段 */
    @Test
    void loginMissingUsernameReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/student/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20001))
                .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("username"));
    }

    /** 04 §2.6：匿名访问受保护资源 401 / 10001 */
    @Test
    void protectedEndpointWithoutTokenReturns401NotLogin() throws Exception {
        mockMvc.perform(get("/api/student/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(10001));
    }

    /** 04 §2.6：伪造/过期 token 401 / 10002 */
    @Test
    void protectedEndpointWithBadTokenReturns401TokenInvalid() throws Exception {
        mockMvc.perform(get("/api/student/profile")
                        .header("Authorization", "Bearer not-a-valid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(10002));
    }

    /** D3：admin token 打 student 接口 → 401 / 10002（双端互不可用） */
    @Test
    void adminTokenOnStudentEndpointReturns401() throws Exception {
        JwtUtil.IssuedToken adminToken = jwtService.issue(JwtService.SIDE_ADMIN, 1L, "admin");
        when(sessionManager.exists(any(), any())).thenReturn(true);
        mockMvc.perform(get("/api/student/profile")
                        .header("Authorization", "Bearer " + adminToken.token()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(10002));
    }

    /** 04 §2.1：成功响应 code=0 + data 结构（C-A1-02 登录态载荷） */
    @Test
    void studentLoginReturnsContractShape() throws Exception {
        var brief = new StudentBriefVo(
                101L, "stu_demo", null, null, "secret", EnableStatus.ACTIVE, true, true);
        when(studentAuthService.login(any(), any()))
                .thenReturn(new StudentLoginVo("fake-token", 7200L, brief));

        mockMvc.perform(post("/api/student/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"stu_demo\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.data.token").value("fake-token"))
                .andExpect(jsonPath("$.data.expires_in").value(7200))
                .andExpect(jsonPath("$.data.student.id").value("101"))
                .andExpect(jsonPath("$.data.student.guide_completed").value(true));
    }

    /** 04 B-B12-01：后台登录载荷含 must_change_password 与 user */
    @Test
    void adminLoginReturnsContractShape() throws Exception {
        var user = new AdminUserBriefVo(1L, "admin", "超管", EnableStatus.ACTIVE, null);
        when(adminAuthService.login(any(), any()))
                .thenReturn(new AdminLoginVo("fake-admin-token", 7200L, false, user));

        mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.must_change_password").value(false))
                .andExpect(jsonPath("$.data.user.username").value("admin"));
    }

    /** 04 C-A1-03：登出 data 恒为 {}（空对象） */
    @Test
    void logoutReturnsEmptyObject() throws Exception {
        JwtUtil.IssuedToken token = jwtService.issue(JwtService.SIDE_STUDENT, 101L, "stu_demo");
        when(sessionManager.exists(any(), any())).thenReturn(true);

        mockMvc.perform(post("/api/student/auth/logout")
                        .header("Authorization", "Bearer " + token.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isEmpty());
    }
}
