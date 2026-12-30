package com.skillroute;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillroute.client.BilibiliVideoClient;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 阶段 2 批 2 集成测试（连真实 MySQL/Redis）：
 * B1 五类资源 CRUD+状态流转+删除矩阵 / B2 录入与两步导入（B 站元数据 mock）/
 * A3 加入退出与进度 / A2 首页聚合匿名与登录态。
 * 测试数据 it_ 前缀；B 站外部调用 mock 隔离（外部模型与第三方在测试中隔离）。
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.security.rate.dim=it",
        "app.security.rate.window-minutes=10",
        "app.security.rate.ip-acct=50",
        "app.security.rate.ip=500"
})
class Batch2IntegrationTest {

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
    private com.skillroute.redis.RecheckNoticeManager recheckNoticeManager;
    @Autowired
    private com.skillroute.service.AdminBilibiliVideoService adminBilibiliVideoService;

    /** B 站元数据拉取 mock（外部依赖隔离，BR-BILI-02 链路在真实网络下另行验证） */
    @MockBean
    private BilibiliVideoClient bilibiliVideoClient;

    @BeforeEach
    void stubBilibili() {
        when(bilibiliVideoClient.fetchMetadata(anyString())).thenAnswer(inv -> {
            String bv = inv.getArgument(0);
            return new BilibiliVideoClient.VideoMetadata(
                    bv, "IT测试视频-" + bv, "https://example.com/cover.jpg", 600, "UP主测试");
        });
        when(bilibiliVideoClient.checkReachable(anyString())).thenReturn(true);
    }

    /** B1 内容管理全链路 → C 端可见 → A3 加入/进度/退出 → A2 首页 → 删除矩阵 */
    @Test
    void contentPublishAndStudentJourneyFlow() throws Exception {
        String adminToken = login(ADMIN, PWD);
        long stamp = NOW;

        // ---- B1 内容五件套创建 ----
        long subjectId = createSubject(adminToken, "it学科_" + stamp);
        long stageId = createStage(adminToken, subjectId, "it阶段_" + stamp);
        // 一级知识域须与阶段同名（B-B1-15 同名约定校验，2026-12-27）
        long kp1 = createKnowledgePoint(adminToken, subjectId, 0, 1, "it阶段_" + stamp);
        long kp2 = createKnowledgePoint(adminToken, subjectId, kp1, 2, "it标签_" + stamp);

        // 视频（元数据 mock）→ 课程（挂知识点）
        MvcResult videoCreate = mockMvc.perform(post("/api/admin/bilibili-videos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bv_code\":\"BV" + tenDigits(stamp) + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        long videoId = Long.parseLong(read(videoCreate, "data.id"));

        MvcResult courseCreate = mockMvc.perform(post("/api/admin/courses")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"course_name\":\"it课程_" + stamp + "\",\"stage_id\":" + stageId
                                + ",\"video_id\":" + videoId
                                + ",\"knowledge_point_ids\":[" + kp2 + "]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        long courseId = Long.parseLong(read(courseCreate, "data.id"));

        // 路线（编排）→ 全量发布（状态机）
        MvcResult routeCreate = mockMvc.perform(post("/api/admin/routes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"route_name\":\"it路线_" + stamp + "\",\"stages\":[{\"stage_id\":"
                                + stageId + ",\"sort_order\":1}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        long routeId = Long.parseLong(read(routeCreate, "data.id"));

        publish(adminToken, "subject", subjectId);
        publish(adminToken, "stage", stageId);
        publish(adminToken, "course", courseId);
        // 发布守卫（2026-12-25）：标签上线要求知识域先发布
        publish(adminToken, "knowledge-point", kp1);
        publish(adminToken, "knowledge-point", kp2);
        publish(adminToken, "route", routeId);

        // 非法流转：draft→offline 409 30002（subject 已 published，offline→offline 幂等后试非法边）
        mockMvc.perform(put("/api/admin/content/route/" + routeId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"target_status\":\"draft\"}"))
                .andExpect(status().isBadRequest()); // @Pattern 仅允许 published/offline

        // ---- 删除闸门（2026-12-24 从下往上）：阶段其下有课程/被路线引用 → 409 30004；课程确认即删（移至清理段断言） ----
        mockMvc.perform(delete("/api/admin/stages/" + stageId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30004));

        // ---- C 端匿名可见 ----
        MvcResult list = mockMvc.perform(get("/api/student/routes")
                        .param("keyword", "it路线_" + stamp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        assertEquals(1, objectMapper.readTree(list.getResponse().getContentAsString())
                .path("data").path("list").size(), "匿名路线列表应含已发布路线");

        mockMvc.perform(get("/api/student/routes/" + routeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stages[0].courses[0].id").value(courseId))
                .andExpect(jsonPath("$.data.join_status.login_required").value(true));

        mockMvc.perform(get("/api/student/courses/" + courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.video.bv_code").value("BV" + tenDigits(stamp)))
                .andExpect(jsonPath("$.data.knowledge_points[0].id").value(kp2));

        // ---- A3 学员旅程 ----
        String stuToken = registerStudent("it_stu2_" + stamp);

        // 加入（幂等：连点两次 joined）
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/student/routes/" + routeId + "/join")
                            .header("Authorization", "Bearer " + stuToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("joined"));
        }

        // 进度：开始 → 学完（幂等）
        mockMvc.perform(post("/api/student/courses/" + courseId + "/progress/start")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("started"));
        mockMvc.perform(post("/api/student/courses/" + courseId + "/progress/complete")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("completed"));
        mockMvc.perform(post("/api/student/courses/" + courseId + "/progress/complete")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("completed"));

        // 在学列表：progress rate=1（1/1）
        MvcResult myRoutes = mockMvc.perform(get("/api/student/my/routes")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode myData = objectMapper.readTree(myRoutes.getResponse().getContentAsString()).path("data");
        JsonNode first = myData.path("list").get(0);
        assertEquals(1.0, first.path("progress").path("rate").asDouble(), 0.0001,
                "完成率应为 1.0");

        // 路线详情登录态：join_status=joined + progress=completed
        mockMvc.perform(get("/api/student/routes/" + routeId)
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.join_status").value("joined"))
                .andExpect(jsonPath("$.data.stages[0].courses[0].progress.status").value("completed"));

        // ---- A2 首页 ----
        mockMvc.perform(get("/api/student/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.login").value(false))
                .andExpect(jsonPath("$.data.public_routes").isArray());
        mockMvc.perform(get("/api/student/home")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.login").value(true))
                .andExpect(jsonPath("$.data.continue_learning.course_id").value(String.valueOf(courseId)))
                .andExpect(jsonPath("$.data.recommendations.source").value("rule"))
                .andExpect(jsonPath("$.data.learning_stats.learned_courses").value("1"));

        // 退出（进度保留）→ 在学列表仍可见 exited 记录
        mockMvc.perform(post("/api/student/routes/" + routeId + "/exit")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("exited"));
        mockMvc.perform(get("/api/student/my/routes")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].status").value("exited"));

        // ---- 清理：自内向外删除（从下往上 03 §4.2；阶段须先解除路线引用）----
        // 课程确认即删（2026-12-24 无引用矩阵）
        mockMvc.perform(delete("/api/admin/courses/" + courseId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/bilibili-videos/" + videoId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/knowledge-points/" + kp2)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/knowledge-points/" + kp1)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        // 路线先删（阶段被任何路线引用即禁删）
        mockMvc.perform(delete("/api/admin/routes/" + routeId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/stages/" + stageId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/subjects/" + subjectId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
    }

    /** 发布守卫（全链到学科 409）+ 最小标签题目引用闸门 + 学科/阶段题目闸门已移除（2026-12-25 拍板） */
    @Test
    void publishGuardsAndQuestionGates() throws Exception {
        String adminToken = login(ADMIN, PWD);
        long stamp = NOW;

        long subjectId = createSubject(adminToken, "it守卫学科_" + stamp);
        long stageId = createStage(adminToken, subjectId, "it守卫阶段_" + stamp);
        long stage2Id = createStage(adminToken, subjectId, "it守卫阶段2_" + stamp);
        // 一级知识域须与阶段同名（B-B1-15 同名约定校验，2026-12-27）
        long kp1 = createKnowledgePoint(adminToken, subjectId, 0, 1, "it守卫阶段_" + stamp);
        long kp2 = createKnowledgePoint(adminToken, subjectId, kp1, 2, "it守卫标签_" + stamp);

        // 视频（元数据 mock）→ 课程（挂 stage，阶段尚未发布）
        MvcResult videoCreate = mockMvc.perform(post("/api/admin/bilibili-videos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bv_code\":\"BV" + tenDigits(stamp) + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long videoId = Long.parseLong(read(videoCreate, "data.id"));
        MvcResult courseCreate = mockMvc.perform(post("/api/admin/courses")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"course_name\":\"it守卫课程_" + stamp + "\",\"stage_id\":" + stageId
                                + ",\"video_id\":" + videoId + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long courseId = Long.parseLong(read(courseCreate, "data.id"));

        // 路线挂未发布的 stage2
        MvcResult routeCreate = mockMvc.perform(post("/api/admin/routes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"route_name\":\"it守卫路线_" + stamp + "\",\"stages\":[{\"stage_id\":"
                                + stage2Id + ",\"sort_order\":1}]}"))
                .andExpect(status().isCreated())
                .andReturn();
        long routeId = Long.parseLong(read(routeCreate, "data.id"));

        // ---- 发布守卫（409 code=30002 + 明确文案） ----
        publish(adminToken, "subject", subjectId);
        // 课程先于其阶段
        mockMvc.perform(put("/api/admin/content/course/" + courseId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"target_status\":\"published\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30002))
                .andExpect(jsonPath("$.message").value("所属阶段未发布，请先发布阶段后再发布课程"));
        publish(adminToken, "stage", stageId);
        publish(adminToken, "course", courseId);
        // 最小标签先于其知识域
        mockMvc.perform(put("/api/admin/content/knowledge-point/" + kp2 + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"target_status\":\"published\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30002))
                .andExpect(jsonPath("$.message").value("所属知识域未发布，请先发布知识域"));
        publish(adminToken, "knowledge-point", kp1);
        publish(adminToken, "knowledge-point", kp2);
        // 路线含未发布阶段
        mockMvc.perform(put("/api/admin/content/route/" + routeId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"target_status\":\"published\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30002))
                .andExpect(jsonPath("$.message").value("存在 1 个未发布阶段，请先发布阶段后再发布路线"));
        publish(adminToken, "stage", stage2Id);
        publish(adminToken, "route", routeId);

        // ---- 一次性题目行（SQL 造，测最小标签题目闸门 + 学科/阶段闸门已移除） ----
        jdbcTemplate.update("INSERT INTO question (bank_type, create_time, update_time) "
                + "VALUES ('practice', NOW(3), NOW(3))");
        Long qId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM question", Long.class);
        jdbcTemplate.update("INSERT INTO question_version (question_id, version_no, question_type, "
                + "subject_id, stage_id, difficulty, content, answer, status, source, create_time, update_time) "
                + "VALUES (?, 1, 'single', ?, ?, 'easy', '守卫测试题干', 'A', 'onshelf', 'manual', NOW(3), NOW(3))",
                qId, subjectId, stageId);
        Long verId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM question_version", Long.class);
        jdbcTemplate.update("INSERT INTO question_knowledge_rel (question_version_id, knowledge_point_id, "
                + "create_time) VALUES (?, ?, NOW(3))", verId, kp2);

        // 最小标签被题目（任何状态）引用 → 409
        mockMvc.perform(delete("/api/admin/knowledge-points/" + kp2)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30004))
                .andExpect(jsonPath("$.message")
                        .value("仍被 1 道题目引用（含草稿/已下架），请先删除题目后再删除知识点"));

        // ---- 自内向外删除：题目闸门已从学科/阶段移除 ----
        mockMvc.perform(delete("/api/admin/courses/" + courseId)
                        .header("Authorization", "Bearer " + adminToken).param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/routes/" + routeId)
                        .header("Authorization", "Bearer " + adminToken).param("confirm", "true"))
                .andExpect(status().isOk());
        // 解除标签题目引用后标签可删；同名域须先于阶段删（阶段删除闸门1：同学科同名知识域禁删）
        jdbcTemplate.update("DELETE FROM question_knowledge_rel WHERE question_version_id = ?", verId);
        mockMvc.perform(delete("/api/admin/knowledge-points/" + kp2)
                        .header("Authorization", "Bearer " + adminToken).param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/knowledge-points/" + kp1)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        // 阶段：版本仍引用 stage_id，但阶段不做题目判断 → 200
        mockMvc.perform(delete("/api/admin/stages/" + stageId)
                        .header("Authorization", "Bearer " + adminToken).param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/stages/" + stage2Id)
                        .header("Authorization", "Bearer " + adminToken).param("confirm", "true"))
                .andExpect(status().isOk());
        // 学科：版本仍引用 subject_id，但学科不做题目判断 → 200
        mockMvc.perform(delete("/api/admin/subjects/" + subjectId)
                        .header("Authorization", "Bearer " + adminToken).param("confirm", "true"))
                .andExpect(status().isOk());

        // 清理一次性题目行
        jdbcTemplate.update("DELETE FROM question_version WHERE id = ?", verId);
        jdbcTemplate.update("DELETE FROM question WHERE id = ?", qId);
    }

    /** B2 两步导入：模板 → 预检 → 确认 → 列表可见；重复 BV 整份拒绝 */
    @Test
    void bilibiliImportFlow() throws Exception {
        String adminToken = login(ADMIN, PWD);

        // 模板下载 200
        mockMvc.perform(get("/api/admin/bilibili-videos/import/template")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 预检：2 行新 BV → batchId 非空
        String bvA = "BV" + tenDigits(NOW + 2);
        String bvB = "BV" + tenDigits(NOW + 3);
        MockMultipartFile file = buildImportFile(bvA, bvB);
        MvcResult preview = mockMvc.perform(multipart("/api/admin/bilibili-videos/import/preview")
                        .file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total_rows").value(2))
                .andExpect(jsonPath("$.data.ok_rows").value(2))
                .andExpect(jsonPath("$.data.error_rows").isEmpty())
                .andReturn();
        String batchId = read(preview, "data.batch_id");
        assertNotNull(batchId, "预检通过应返回 batchId");

        // 确认写入 → imported_count=2
        mockMvc.perform(post("/api/admin/bilibili-videos/import/commit")
                        .header("Authorization", "Bearer " + adminToken)
                        .header("Idempotency-Key", "it-import-" + NOW)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"batch_id\":\"" + batchId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.imported_count").value(2));

        // 列表可见
        MvcResult list = mockMvc.perform(get("/api/admin/bilibili-videos")
                        .param("keyword", bvA)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        assertFalse(objectMapper.readTree(list.getResponse().getContentAsString())
                .path("data").path("list").isEmpty(), "导入后列表应可见");

        // 重复 BV 预检：整份拒绝 error_rows 非空且无 batchId
        MockMultipartFile dupFile = buildImportFile(bvA);
        MvcResult dupPreview = mockMvc.perform(multipart("/api/admin/bilibili-videos/import/preview")
                        .file(dupFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.error_rows[0].field").value("bv_code"))
                .andReturn();
        String dupBatch = read(dupPreview, "data.batch_id");
        assertEquals("", dupBatch, "错误整份拒绝时 batchId 应为空");

        // 清理：逻辑删两条导入视频
        MvcResult cleanupList = mockMvc.perform(get("/api/admin/bilibili-videos")
                        .param("keyword", "it视频" )
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        JsonNode videos = objectMapper.readTree(cleanupList.getResponse().getContentAsString())
                .path("data").path("list");
        for (JsonNode v : videos) {
            String bv = v.path("bv_code").asText();
            if (bv.equals(bvA) || bv.equals(bvB)) {
                mockMvc.perform(delete("/api/admin/bilibili-videos/" + v.path("id").asText())
                                .header("Authorization", "Bearer " + adminToken)
                                .param("confirm", "true"))
                        .andExpect(status().isOk());
            }
        }
    }

    /** B-B1-14/15 知识点两级约束：二级父级必须同学科一级点，违规 400 */
    @Test
    void knowledgePointHierarchyValidation() throws Exception {
        String adminToken = login(ADMIN, PWD);
        long subjectA = createSubject(adminToken, "itKpA_" + NOW);
        long subjectB = createSubject(adminToken, "itKpB_" + NOW);
        // 一级知识域须与阶段同名（B-B1-15，2026-12-27）→ 先建同名阶段
        long parentStage = createStage(adminToken, subjectA, "itParent_" + NOW);
        long parentA = createKnowledgePoint(adminToken, subjectA, 0, 1, "itParent_" + NOW);

        // 跨学科父级 → 400 20001 指向 parent_id
        mockMvc.perform(post("/api/admin/knowledge-points")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject_id\":" + subjectB + ",\"parent_id\":" + parentA
                                + ",\"kp_name\":\"itChild\",\"kp_level\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20001));

        // 一级点无子级可删；有子级禁删 409 30004
        long child = createKnowledgePoint(adminToken, subjectA, parentA, 2, "itChild_" + NOW);
        mockMvc.perform(delete("/api/admin/knowledge-points/" + parentA)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30004));

        mockMvc.perform(delete("/api/admin/knowledge-points/" + child)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/knowledge-points/" + parentA)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/stages/" + parentStage)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/subjects/" + subjectA)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/subjects/" + subjectB)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
    }

    /** B-B1-07 阶段改名同步同名知识域（2026-12-26 拍板）；新名撞同学科知识域 409 30003 */
    @Test
    void stageRenameSyncsKnowledgeDomain() throws Exception {
        String adminToken = login(ADMIN, PWD);
        long subjectId = createSubject(adminToken, "itRnSub_" + NOW);
        String oldName = "itRnStage1_" + NOW;
        String newName = "itRnStage1x_" + NOW;
        String otherName = "itRnStage2_" + NOW;
        long stageId = createStage(adminToken, subjectId, oldName);
        long otherStageId = createStage(adminToken, subjectId, otherName);
        long domainId = createKnowledgePoint(adminToken, subjectId, 0, 1, oldName);
        createKnowledgePoint(adminToken, subjectId, 0, 1, otherName);

        // 改名 → 同名知识域 kp_name 同步
        mockMvc.perform(put("/api/admin/stages/" + stageId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage_name\":\"" + newName + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stage_name").value(newName));
        String synced = jdbcTemplate.queryForObject(
                "select kp_name from knowledge_point where id = ?", String.class, domainId);
        assertEquals(newName, synced, "阶段改名后同名知识域应同步改名");

        // 新名撞同学科已有知识域 → 409 30003，且阶段名保持不变
        mockMvc.perform(put("/api/admin/stages/" + stageId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage_name\":\"" + otherName + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30003));
        String unchanged = jdbcTemplate.queryForObject(
                "select stage_name from stage where id = ?", String.class, stageId);
        assertEquals(newName, unchanged, "冲突拒绝后阶段名不应被修改");

        // 清理（先知识点后阶段再学科，避开删除闸门）
        for (long kpId : jdbcTemplate.queryForList(
                "select id from knowledge_point where subject_id = ? and deleted = 0",
                Long.class, subjectId)) {
            mockMvc.perform(delete("/api/admin/knowledge-points/" + kpId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(delete("/api/admin/stages/" + stageId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/stages/" + otherStageId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/subjects/" + subjectId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
    }

    /** B-B1-15/16 同名约定三件套（2026-12-27 拍板）：创建校验 + 域改名同步阶段名 + 阶段冲突 409 */
    @Test
    void knowledgeDomainNameSyncRules() throws Exception {
        String adminToken = login(ADMIN, PWD);
        long subjectId = createSubject(adminToken, "itDnSub_" + NOW);
        String stageName = "itDnStage_" + NOW;
        String otherStageName = "itDnStage2_" + NOW;
        String renamed = "itDnRenamed_" + NOW;
        long stageId = createStage(adminToken, subjectId, stageName);
        long otherStageId = createStage(adminToken, subjectId, otherStageName);

        // 创建一级知识域：域名与阶段不同名 → 400 20001（fieldErrors 指向 kp_name）
        mockMvc.perform(post("/api/admin/knowledge-points")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject_id\":" + subjectId + ",\"parent_id\":0"
                                + ",\"kp_name\":\"itDnNotMatch_" + NOW + "\",\"kp_level\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20001));

        // 同名 → 201
        long domainId = createKnowledgePoint(adminToken, subjectId, 0, 1, stageName);

        // 域改名 → 同步改对应阶段名（选 A）
        mockMvc.perform(put("/api/admin/knowledge-points/" + domainId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"kp_name\":\"" + renamed + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kp_name").value(renamed));
        String stageSynced = jdbcTemplate.queryForObject(
                "select stage_name from stage where id = ?", String.class, stageId);
        assertEquals(renamed, stageSynced, "知识域改名应同步修改对应阶段名");

        // 新名撞该学科既有阶段 → 409 30003，阶段名与域名均保持不变
        mockMvc.perform(put("/api/admin/knowledge-points/" + domainId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"kp_name\":\"" + otherStageName + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30003));
        assertEquals(renamed, jdbcTemplate.queryForObject(
                "select stage_name from stage where id = ?", String.class, stageId), "冲突拒绝后阶段名不应变");
        assertEquals(renamed, jdbcTemplate.queryForObject(
                "select kp_name from knowledge_point where id = ?", String.class, domainId), "冲突拒绝后域名不应变");

        // 清理（先知识点后阶段再学科）
        mockMvc.perform(delete("/api/admin/knowledge-points/" + domainId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/stages/" + stageId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/stages/" + otherStageId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/subjects/" + subjectId)
                        .header("Authorization", "Bearer " + adminToken)
                        .param("confirm", "true"))
                .andExpect(status().isOk());
    }

    /** 定时检测通知（2026-12-28）：写入→读后即清→清除防误报 */
    @Test
    void recheckNoticeConsumeOnce() {
        recheckNoticeManager.save(3);
        assertEquals(3, adminBilibiliVideoService.getRecheckNotice(), "首次读取应返回失效数");
        assertEquals(0, adminBilibiliVideoService.getRecheckNotice(), "读后即清，二次读取为 0");
        recheckNoticeManager.save(0);
        assertEquals(0, adminBilibiliVideoService.getRecheckNotice(), "失效=0 清除通知后为 0");
    }

    // ---- 辅助 ----

    private long createSubject(String token, String name) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/admin/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject_name\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return Long.parseLong(read(r, "data.id"));
    }

    private long createStage(String token, long subjectId, String name) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/admin/stages")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject_id\":" + subjectId + ",\"stage_name\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return Long.parseLong(read(r, "data.id"));
    }

    private long createKnowledgePoint(String token, long subjectId, long parentId,
                                      int level, String name) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/admin/knowledge-points")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject_id\":" + subjectId + ",\"parent_id\":" + parentId
                                + ",\"kp_name\":\"" + name + "\",\"kp_level\":" + level + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return Long.parseLong(read(r, "data.id"));
    }

    private void publish(String token, String type, long id) throws Exception {
        mockMvc.perform(put("/api/admin/content/" + type + "/" + id + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"target_status\":\"published\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("published"));
    }

    private String registerStudent(String username) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/student/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"Passw0rd!\""
                                + ",\"agreed\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        String token = read(r, "data.token");
        assertNotNull(token, "注册应返回 token");
        return token;
    }

    private MockMultipartFile buildImportFile(String... bvCodes) throws Exception {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("视频");
            Row head = sheet.createRow(0);
            head.createCell(0).setCellValue("BV号");
            head.createCell(1).setCellValue("名称");
            for (int i = 0; i < bvCodes.length; i++) {
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(bvCodes[i]);
                row.createCell(1).setCellValue("");
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            wb.write(out);
            return new MockMultipartFile("file", "import.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    out.toByteArray());
        }
    }

    /** BV 号后缀：恰 10 位数字（BV+10=12 位格式约束） */
    private String tenDigits(long seed) {
        return String.format("%010d", Math.abs(seed % 10000000000L));
    }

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
