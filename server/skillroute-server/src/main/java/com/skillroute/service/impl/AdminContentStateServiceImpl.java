package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.skillroute.constant.ErrorCode;
import com.skillroute.context.AuthUser;
import com.skillroute.domain.entity.Course;
import com.skillroute.enums.ContentStatus;
import com.skillroute.enums.QuestionStatus;
import com.skillroute.domain.entity.KnowledgePoint;
import com.skillroute.domain.entity.QuestionKnowledgeRel;
import com.skillroute.domain.entity.QuestionVersion;
import com.skillroute.domain.entity.Route;
import com.skillroute.domain.entity.RouteStage;
import com.skillroute.domain.entity.Stage;
import com.skillroute.domain.entity.Subject;
import com.skillroute.domain.vo.ContentStatusVo;
import com.skillroute.mapper.CourseMapper;
import com.skillroute.mapper.KnowledgePointMapper;
import com.skillroute.mapper.QuestionKnowledgeRelMapper;
import com.skillroute.mapper.QuestionVersionMapper;
import com.skillroute.mapper.RouteMapper;
import com.skillroute.mapper.RouteStageMapper;
import com.skillroute.mapper.StageMapper;
import com.skillroute.mapper.SubjectMapper;
import com.skillroute.service.AdminContentStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import com.skillroute.constant.ContentMessageConstant;
import com.skillroute.constant.MessageConstant;
import com.skillroute.exception.ResourceNotFoundException;
import com.skillroute.exception.StateNotAllowedException;
import com.skillroute.exception.ValidationException;

/**
 * B1 内容状态流转（B-B1-23，BR-CONT-04/05）：
 * 五类资源统一状态机；一步制发布（内容无审核流）；
 * 级联规则（2026-12-24 拍板）：递归全链路 + 严格对称恢复，只动 published↔offline，草稿一律不动；
 * 最小标签级联其题目 onshelf↔offshelf（级联恢复自动上架跳过再审，2026-12-25 拍板）；
 * 发布守卫（2026-12-25 拍板）：上线任何节点须上级链全部已发布（全链到学科）。
 */
@Service
@RequiredArgsConstructor
public class AdminContentStateServiceImpl implements AdminContentStateService {

    private final SubjectMapper subjectMapper;
    private final StageMapper stageMapper;
    private final CourseMapper courseMapper;
    private final KnowledgePointMapper knowledgePointMapper;
    private final RouteMapper routeMapper;
    private final RouteStageMapper routeStageMapper;
    private final QuestionKnowledgeRelMapper questionKnowledgeRelMapper;
    private final QuestionVersionMapper questionVersionMapper;
    private final OperLogServiceImpl operLogService;

    /** 合法状态转换表（04 B-B1-23 状态机）：from → 允许的 to 集合 */
    private static final Map<ContentStatus, List<ContentStatus>> TRANSITIONS = Map.of(
            ContentStatus.DRAFT, List.of(ContentStatus.PUBLISHED),
            ContentStatus.PUBLISHED, List.of(ContentStatus.OFFLINE),
            ContentStatus.OFFLINE, List.of(ContentStatus.PUBLISHED));

    /**
     * B-B1-23 内容状态流转（当前=目标幂等返回；非法转换 409 code=30002）
     * @param type 内容类型（五类白名单）
     * @param id 内容 ID
     * @param targetStatus 目标状态 2=已发布/3=已下线
     * @param operator 当前操作人
     * @return 流转结果
     */
    @Transactional
    @Override
    public ContentStatusVo changeStatus(String type, Long id, ContentStatus targetStatus, AuthUser operator) {
        // 目标白名单（04 B-B1-23：target_status 仅允许 2=已发布/3=已下线，draft 作目标=参数非法 400）
        if (targetStatus != ContentStatus.PUBLISHED && targetStatus != ContentStatus.OFFLINE) {
            throw new ValidationException(MessageConstant.PARAM_INVALID,
                    List.of(new com.skillroute.result.R.FieldErrorItem("targetStatus",
                            "目标状态仅允许 2=已发布/3=已下线")));
        }
        ContentStatus current = currentStatus(type, id);
        Map<String, Long> cascadeCounts = Map.of();
        if (!current.equals(targetStatus)) {
            List<ContentStatus> allowed = TRANSITIONS.getOrDefault(current, List.of());
            if (!allowed.contains(targetStatus)) {
                throw new StateNotAllowedException(ContentMessageConstant.STATE_TRANSITION_INVALID);
            }
            // 发布守卫（2026-12-25）：上线须上级链全部已发布（全链到学科）；下线方向不设守卫
            if (targetStatus == ContentStatus.PUBLISHED) {
                requireAncestorsPublished(type, id);
            }
            applyStatus(type, id, targetStatus, operator);
            cascadeCounts = cascade(type, id, targetStatus, operator);
        }
        operLogService.success("content", "content_status", statusDetail(type, id, targetStatus, cascadeCounts),
                operator);
        return new ContentStatusVo(id, type, targetStatus, LocalDateTime.now());
    }

    // ---- 级联（2026-12-24 拍板：递归全链路 + 严格对称；草稿不动） ----

    /**
     * 级联状态流转入口：target=offline → 全链路 published→offline；
     * target=published → 全链路 offline→published（严格对称，手动下线的子内容一并恢复）。
     * @param type 顶层内容类型
     * @param id 顶层内容 ID
     * @param target 目标状态（published/offline）
     * @param operator 操作人
     * @return 各类型级联更新行数（供操作日志留痕）
     */
    private Map<String, Long> cascade(String type, Long id, ContentStatus target, AuthUser operator) {
        ContentStatus from = target == ContentStatus.PUBLISHED ? ContentStatus.OFFLINE : ContentStatus.PUBLISHED;
        Map<String, Long> counts = new LinkedHashMap<>();
        switch (type) {
            case "subject" -> cascadeSubject(id, from, target, operator, counts);
            case "stage" -> cascadeStage(id, from, target, operator, counts);
            case "knowledge-point" -> cascadeKnowledgePoint(id, from, target, operator, counts);
            default -> { /* course / route 无下级 */ }
        }
        return counts;
    }

    /** 学科：阶段（仅递归处于目标态的阶段，草稿阶段整支跳过） */
    private void cascadeSubject(Long subjectId, ContentStatus from, ContentStatus to, AuthUser operator,
                                Map<String, Long> counts) {
        bump(counts, "stage", stageMapper.update(null, new UpdateWrapper<Stage>()
                .eq("subject_id", subjectId).eq("deleted", 0).eq("status", from)
                .set("status", to).set("update_user", operator.userId())));
        List<Stage> stages = stageMapper.selectList(new QueryWrapper<Stage>()
                .eq("subject_id", subjectId).eq("deleted", 0).eq("status", to));
        stages.forEach(s -> cascadeStage(s.getId(), from, to, operator, counts));
    }

    /** 阶段：课程 + 同学科同名知识域（含其最小标签）+ 引用该阶段的路线 */
    private void cascadeStage(Long stageId, ContentStatus from, ContentStatus to, AuthUser operator,
                              Map<String, Long> counts) {
        Stage stage = stageMapper.selectById(stageId);
        if (stage == null || (stage.getDeleted() != null && stage.getDeleted() != 0)) {
            return;
        }
        bump(counts, "course", courseMapper.update(null, new UpdateWrapper<Course>()
                .eq("stage_id", stageId).eq("deleted", 0).eq("status", from)
                .set("status", to).set("update_user", operator.userId())));
        // 同学科同名知识域（同名约定，03 §4.4）→ 其下最小标签
        KnowledgePoint domain = knowledgePointMapper.selectOne(new QueryWrapper<KnowledgePoint>()
                .eq("subject_id", stage.getSubjectId()).eq("kp_level", 1)
                .eq("kp_name", stage.getStageName()).eq("deleted", 0)
                .last("LIMIT 1"));
        if (domain != null) {
            cascadeKnowledgePoint(domain.getId(), from, to, operator, counts);
        }
        // 引用该阶段的路线
        List<RouteStage> refs = routeStageMapper.selectList(
                new QueryWrapper<RouteStage>().eq("stage_id", stageId));
        if (!refs.isEmpty()) {
            Set<Long> routeIds = refs.stream().map(RouteStage::getRouteId).collect(Collectors.toSet());
            bump(counts, "route", routeMapper.update(null, new UpdateWrapper<Route>()
                    .in("id", routeIds).eq("deleted", 0).eq("status", from)
                    .set("status", to).set("update_user", operator.userId())));
        }
    }

    /** 知识域（kp_level=1）：其下最小标签；最小标签级联其题目 onshelf↔offshelf */
    private void cascadeKnowledgePoint(Long kpId, ContentStatus from, ContentStatus to, AuthUser operator,
                                       Map<String, Long> counts) {
        KnowledgePoint kp = knowledgePointMapper.selectById(kpId);
        if (kp == null || (kp.getDeleted() != null && kp.getDeleted() != 0)) {
            return;
        }
        if (kp.getKpLevel() != null && kp.getKpLevel() == 1) {
            // 知识域自身（顶层操作已落库时 WHERE status=from 不命中，幂等）
            bump(counts, "knowledge-point", knowledgePointMapper.update(null,
                    new UpdateWrapper<KnowledgePoint>()
                            .eq("id", kpId).eq("status", from)
                            .set("status", to).set("update_user", operator.userId())));
            bump(counts, "knowledge-point", knowledgePointMapper.update(null,
                    new UpdateWrapper<KnowledgePoint>()
                            .eq("parent_id", kpId).eq("deleted", 0).eq("status", from)
                            .set("status", to).set("update_user", operator.userId())));
            // 处于目标态的标签（含刚更新的与遗留不一致的）→ 级联其题目
            List<KnowledgePoint> labels = knowledgePointMapper.selectList(
                    new QueryWrapper<KnowledgePoint>()
                            .eq("parent_id", kpId).eq("deleted", 0).eq("status", to));
            cascadeQuestions(labels.stream().map(KnowledgePoint::getId).toList(),
                    from, to, operator, counts);
        } else if (kp.getKpLevel() != null && kp.getKpLevel() == 2) {
            // 顶层最小标签（applyStatus 已置为 to）→ 级联其题目
            cascadeQuestions(List.of(kpId), from, to, operator, counts);
        }
    }

    /**
     * 最小标签 → 题目级联：关联版本 onshelf↔offshelf（只动上架/下架态，draft/pending/rejected 不动；
     * 级联恢复自动上架跳过再审，2026-12-25 拍板）
     */
    private void cascadeQuestions(List<Long> labelIds, ContentStatus from, ContentStatus to, AuthUser operator,
                                  Map<String, Long> counts) {
        if (labelIds == null || labelIds.isEmpty()) {
            return;
        }
        List<QuestionKnowledgeRel> rels = questionKnowledgeRelMapper.selectList(
                new QueryWrapper<QuestionKnowledgeRel>().in("knowledge_point_id", labelIds));
        if (rels.isEmpty()) {
            return;
        }
        // 内容态 ↔ 题目版本态映射：published→onshelf、offline→offshelf
        QuestionStatus versionFrom = from == ContentStatus.PUBLISHED ? QuestionStatus.ONSHELF : QuestionStatus.OFFSHELF;
        QuestionStatus versionTo = to == ContentStatus.PUBLISHED ? QuestionStatus.ONSHELF : QuestionStatus.OFFSHELF;
        Set<Long> versionIds = rels.stream()
                .map(QuestionKnowledgeRel::getQuestionVersionId).collect(Collectors.toSet());
        bump(counts, "question", questionVersionMapper.update(null,
                new UpdateWrapper<QuestionVersion>()
                        .in("id", versionIds).eq("status", versionFrom).eq("deleted", 0)
                        .set("status", versionTo).set("update_user", operator.userId())));
    }

    // ---- 发布守卫（2026-12-25 拍板：全链到学科） ----

    /**
     * 上线前校验上级链全部已发布（只查顶层；级联自顶向下天然满足，409 code=30002）。
     * 知识域→阶段为同名约定：同名阶段不存在时跳过该级（失配可用性兜底）。
     */
    private void requireAncestorsPublished(String type, Long id) {
        switch (type) {
            case "stage" -> {
                Stage stage = requireStage(id);
                requirePublished(subjectOfStage(stage), ContentMessageConstant.GUARD_SUBJECT_FOR_STAGE);
            }
            case "course" -> {
                Course course = requireCourse(id);
                Stage stage = requireStage(course.getStageId());
                requirePublished(stage, ContentMessageConstant.GUARD_STAGE_FOR_COURSE);
                requirePublished(subjectOfStage(stage), ContentMessageConstant.GUARD_SUBJECT_FOR_COURSE);
            }
            case "knowledge-point" -> {
                KnowledgePoint kp = requireKnowledgePoint(id);
                if (kp.getKpLevel() != null && kp.getKpLevel() == 1) {
                    Stage sameNameStage = sameNameStageOf(kp.getSubjectId(), kp.getKpName());
                    if (sameNameStage != null) {
                        requirePublished(sameNameStage, ContentMessageConstant.GUARD_STAGE_FOR_DOMAIN);
                    }
                    requirePublished(requireSubject(kp.getSubjectId()),
                            "所属学科未发布，请先发布学科后再发布知识域");
                } else {
                    KnowledgePoint domain = requireKnowledgePoint(kp.getParentId());
                    requirePublished(domain, ContentMessageConstant.GUARD_DOMAIN_FOR_TAG);
                    Stage sameNameStage = sameNameStageOf(domain.getSubjectId(), domain.getKpName());
                    if (sameNameStage != null) {
                        requirePublished(sameNameStage, ContentMessageConstant.GUARD_STAGE_FOR_TAG);
                    }
                    requirePublished(requireSubject(domain.getSubjectId()),
                            "所属学科未发布，请先发布学科后再发布最小标签");
                }
            }
            case "route" -> {
                Route route = requireRoute(id);
                List<RouteStage> refs = routeStageMapper.selectList(
                        new QueryWrapper<RouteStage>().eq("route_id", id));
                if (refs.isEmpty()) {
                    return;
                }
                Set<Long> stageIds = refs.stream().map(RouteStage::getStageId).collect(Collectors.toSet());
                List<Stage> stages = stageMapper.selectList(new QueryWrapper<Stage>()
                        .in("id", stageIds).eq("deleted", 0));
                long unpublished = stages.stream()
                        .filter(s -> s.getStatus() != ContentStatus.PUBLISHED).count();
                if (unpublished > 0) {
                    throw new StateNotAllowedException(String.format(ContentMessageConstant.ROUTE_UNPUBLISHED_STAGES, unpublished));
                }
                Set<Long> subjectIds = stages.stream().map(Stage::getSubjectId).collect(Collectors.toSet());
                long unpublishedSubjects = subjectMapper.selectList(new QueryWrapper<Subject>()
                                .in("id", subjectIds).eq("deleted", 0)).stream()
                        .filter(s -> s.getStatus() != ContentStatus.PUBLISHED).count();
                if (unpublishedSubjects > 0) {
                    throw new StateNotAllowedException(ContentMessageConstant.ROUTE_UNPUBLISHED_SUBJECT);
                }
            }
            default -> { /* subject 无上级 */ }
        }
    }

    private void requirePublished(Object entity, String message) {
        ContentStatus status = null;
        if (entity instanceof Subject s) {
            status = s.getStatus();
        } else if (entity instanceof Stage s) {
            status = s.getStatus();
        } else if (entity instanceof Course c) {
            status = c.getStatus();
        } else if (entity instanceof KnowledgePoint k) {
            status = k.getStatus();
        }
        if (status != ContentStatus.PUBLISHED) {
            throw new StateNotAllowedException(message);
        }
    }

    private Subject subjectOfStage(Stage stage) {
        return requireSubject(stage.getSubjectId());
    }

    /** 同名约定：同学科下 kp_name=stage_name 的阶段（不存在返回 null，守卫跳过该级） */
    private Stage sameNameStageOf(Long subjectId, String stageName) {
        if (stageName == null) {
            return null;
        }
        return stageMapper.selectOne(new QueryWrapper<Stage>()
                .eq("subject_id", subjectId).eq("stage_name", stageName).eq("deleted", 0)
                .last("LIMIT 1"));
    }

    private void bump(Map<String, Long> counts, String key, int rows) {
        if (rows > 0) {
            counts.merge(key, (long) rows, Long::sum);
        }
    }

    private String statusDetail(String type, Long id, ContentStatus target, Map<String, Long> counts) {
        String base = "{\"type\":\"" + type + "\",\"id\":" + id + ",\"status\":" + target.getValue();
        if (counts.isEmpty()) {
            return base + "}";
        }
        String cascadeJson = counts.entrySet().stream()
                .map(e -> "\"" + e.getKey() + "\":" + e.getValue())
                .collect(Collectors.joining(","));
        return base + ",\"cascade\":{" + cascadeJson + "}}";
    }

    // ---- 内部工具 ----

    /**
     * 按类型取当前状态（不存在或已删抛 404 code=30001）
     * @param type 内容类型
     * @param id 内容 ID
     * @return 当前状态
     */
    private ContentStatus currentStatus(String type, Long id) {
        return switch (type) {
            case "subject" -> requireSubject(id).getStatus();
            case "stage" -> requireStage(id).getStatus();
            case "course" -> requireCourse(id).getStatus();
            case "knowledge-point" -> requireKnowledgePoint(id).getStatus();
            case "route" -> requireRoute(id).getStatus();
            default -> throw new ValidationException(MessageConstant.PARAM_INVALID,
                    List.of(new com.skillroute.result.R.FieldErrorItem("type",
                            ContentMessageConstant.CONTENT_TYPE_INVALID)));
        };
    }

    /**
     * 按类型落状态（更新 status/update_user，update_time 由库 ON UPDATE 维护）
     * @param type 内容类型
     * @param id 内容 ID
     * @param status 目标状态
     * @param operator 当前操作人
     */
    private void applyStatus(String type, Long id, ContentStatus status, AuthUser operator) {
        switch (type) {
            case "subject" -> subjectMapper.update(null, new UpdateWrapper<Subject>()
                    .eq("id", id).set("status", status).set("update_user", operator.userId()));
            case "stage" -> stageMapper.update(null, new UpdateWrapper<Stage>()
                    .eq("id", id).set("status", status).set("update_user", operator.userId()));
            case "course" -> courseMapper.update(null, new UpdateWrapper<Course>()
                    .eq("id", id).set("status", status).set("update_user", operator.userId()));
            case "knowledge-point" -> knowledgePointMapper.update(null,
                    new UpdateWrapper<KnowledgePoint>()
                            .eq("id", id).set("status", status).set("update_user", operator.userId()));
            case "route" -> routeMapper.update(null, new UpdateWrapper<Route>()
                    .eq("id", id).set("status", status).set("update_user", operator.userId()));
            default -> throw new ValidationException(MessageConstant.PARAM_INVALID);
        }
    }

    private Subject requireSubject(Long id) {
        Subject s = subjectMapper.selectById(id);
        if (s == null || (s.getDeleted() != null && s.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return s;
    }

    private Stage requireStage(Long id) {
        Stage s = stageMapper.selectById(id);
        if (s == null || (s.getDeleted() != null && s.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return s;
    }

    private Course requireCourse(Long id) {
        Course c = courseMapper.selectById(id);
        if (c == null || (c.getDeleted() != null && c.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return c;
    }

    private KnowledgePoint requireKnowledgePoint(Long id) {
        KnowledgePoint k = knowledgePointMapper.selectById(id);
        if (k == null || (k.getDeleted() != null && k.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return k;
    }

    private Route requireRoute(Long id) {
        Route r = routeMapper.selectById(id);
        if (r == null || (r.getDeleted() != null && r.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return r;
    }
}
