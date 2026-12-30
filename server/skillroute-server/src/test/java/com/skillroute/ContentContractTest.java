package com.skillroute;

import com.skillroute.enums.ContentStatus;
import com.skillroute.enums.RouteJoinStatus;
import com.skillroute.config.JacksonConfig;
import com.skillroute.config.SecurityConfig;
import com.skillroute.controller.admin.AdminBilibiliVideoController;
import com.skillroute.controller.admin.AdminContentStateController;
import com.skillroute.controller.admin.AdminSubjectController;
import com.skillroute.controller.student.StudentHomeController;
import com.skillroute.controller.student.StudentRouteController;
import com.skillroute.constant.ErrorCode;
import com.skillroute.domain.vo.HomeVo;
import com.skillroute.domain.vo.StudentRouteVo;
import com.skillroute.domain.vo.SubjectVo;
import com.skillroute.exception.DeletionNotAllowedException;
import com.skillroute.exception.StateNotAllowedException;
import com.skillroute.properties.JwtProperties;
import com.skillroute.redis.SessionManager;
import com.skillroute.result.PageResult;
import com.skillroute.security.JwtService;
import com.skillroute.service.AdminBilibiliVideoService;
import com.skillroute.service.AdminContentStateService;
import com.skillroute.service.AdminSubjectService;
import com.skillroute.service.StudentHomeService;
import com.skillroute.service.StudentRouteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 批 2 内容管理/路线首页契约冒烟（04 §2.1/2.2/2.4、B-B1/B-B2/C-A2/C-A3）：
 * 参数校验 fieldErrors、业务异常状态码映射、匿名可调 200、未登录 401。
 * RBAC 门禁与真实数据链路由 Batch2IntegrationTest 覆盖。
 */
@WebMvcTest(controllers = {
        AdminSubjectController.class,
        AdminContentStateController.class,
        AdminBilibiliVideoController.class,
        StudentRouteController.class,
        StudentHomeController.class})
@Import({SecurityConfig.class, JacksonConfig.class, JwtService.class, JwtProperties.class})
@TestPropertySource(properties = {
        "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
        "app.jwt.ttl-hours=2"
})
class ContentContractTest {

    @MockBean
    private AdminSubjectService adminSubjectService;
    @MockBean
    private AdminContentStateService adminContentStateService;
    @MockBean
    private AdminBilibiliVideoService adminBilibiliVideoService;
    @MockBean
    private StudentRouteService studentRouteService;
    @MockBean
    private StudentHomeService studentHomeService;
    @MockBean
    private SessionManager sessionManager;
    /** MustChangePasswordFilter 依赖（与 AuthContractTest 同口径） */
    @MockBean
    private com.skillroute.redis.AdminContextCacheManager adminContextCacheManager;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;

    private String adminToken;

    @org.junit.jupiter.api.BeforeEach
    void stubAuth() {
        // 会话校验放行 + 管理端权限码放行（RBAC 机制由批 1 集成测试覆盖）
        when(sessionManager.exists(any(), any())).thenReturn(true);
        when(adminContextCacheManager.get(anyLong())).thenReturn(
                new com.skillroute.redis.AdminContextCacheManager.AdminContext(false, java.util.Set.of(
                        "content:create", "content:update", "content:delete", "content:publish",
                        "bili:add", "bili:update", "bili:delete", "bili:check")));
        adminToken = jwtService.issue(JwtService.SIDE_ADMIN, 1L, "it_contract_admin").token();
    }

    /** 04 §2.4：学科新增缺 subject_name → 400 / 20001 + fieldErrors */
    @Test
    void subjectCreateMissingNameReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/admin/subjects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"缺名称\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20001))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("subjectName"));
    }

    /** B-B1-04：删除引用冲突 409 / 30004（service 抛业务异常 → handler 映射） */
    @Test
    void subjectDeleteReferenceConflictReturns409() throws Exception {
        when(adminSubjectService.delete(eq(1L), any(), any()))
                .thenThrow(new DeletionNotAllowedException(
                        "被 3 道已上架题目引用，请先解除引用"));
        mockMvc.perform(delete("/api/admin/subjects/1")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30004));
    }

    /** B-B1-23：状态机非法流转 409 / 30002 */
    @Test
    void contentStatusIllegalTransitionReturns409() throws Exception {
        when(adminContentStateService.changeStatus(eq("subject"), eq(1L), eq(ContentStatus.OFFLINE), any()))
                .thenThrow(new StateNotAllowedException(
                        "当前状态不允许该流转"));
        mockMvc.perform(put("/api/admin/content/subject/1/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"target_status\":3}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30002));
    }

    /** B-B2-02：BV 号格式非法 → 400 / 20001 */
    @Test
    void bilibiliCreateInvalidBvReturns400() throws Exception {
        mockMvc.perform(post("/api/admin/bilibili-videos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bv_code\":\"not-a-bv\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20001))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("bvCode"));
    }

    /** C-A3-01：路线列表匿名可调（FR-AUTH-05） */
    @Test
    void routeListAnonymousAllowedReturns200() throws Exception {
        when(studentRouteService.listRoutes(any()))
                .thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        mockMvc.perform(get("/api/student/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.list").isArray());
    }

    /** C-A2-01：首页匿名可调且 login=false，公开路线照常返回 */
    @Test
    void homeAnonymousReturnsLoginFalseWithPublicRoutes() throws Exception {
        HomeVo guest = new HomeVo(false, null, null, null, null, null,
                List.of(new StudentRouteVo(1L, "AI 全栈", "desc", null, ContentStatus.PUBLISHED, 3L, 10L)));
        when(studentHomeService.home(null)).thenReturn(guest);
        mockMvc.perform(get("/api/student/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.login").value(false))
                .andExpect(jsonPath("$.data.public_routes[0].route_name").value("AI 全栈"));
    }

    /** C-A3-04：加入路线未登录 → 401 / 10001（学员端接口未登录不放行） */
    @Test
    void joinRouteWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/student/routes/1/join"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(10001));
    }

    /** C-A3-04：加入路线学员登录态 200（token 经 JwtService 签发） */
    @Test
    void joinRouteWithStudentTokenReturns200() throws Exception {
        String token = jwtService.issue(JwtService.SIDE_STUDENT, 9L, "it_contract").token();
        when(studentRouteService.join(eq(1L), any()))
                .thenReturn(new com.skillroute.domain.vo.RouteJoinVo(
                        1L, 9L, 1L, RouteJoinStatus.JOINED, java.time.LocalDateTime.now(), null));
        mockMvc.perform(post("/api/student/routes/1/join")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(1));
    }
}
