package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.ContentStatus;
import com.skillroute.domain.dto.CreateStageDto;
import com.skillroute.domain.dto.UpdateStageDto;
import com.skillroute.domain.entity.Course;
import com.skillroute.domain.entity.KnowledgePoint;
import com.skillroute.domain.entity.Route;
import com.skillroute.domain.entity.RouteStage;
import com.skillroute.domain.entity.Stage;
import com.skillroute.domain.entity.Subject;
import com.skillroute.domain.query.StageQuery;
import com.skillroute.domain.vo.StageVo;
import com.skillroute.mapper.CourseMapper;
import com.skillroute.mapper.KnowledgePointMapper;
import com.skillroute.mapper.RouteMapper;
import com.skillroute.mapper.RouteStageMapper;
import com.skillroute.mapper.StageMapper;
import com.skillroute.mapper.SubjectMapper;
import com.skillroute.result.PageResult;
import com.skillroute.service.AdminStageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import com.skillroute.constant.ContentMessageConstant;
import com.skillroute.constant.MessageConstant;
import com.skillroute.exception.DeletionNotAllowedException;
import com.skillroute.exception.DuplicateException;
import com.skillroute.exception.ResourceNotFoundException;

/**
 * B1 阶段管理（B-B1-05~08，BR-CONT-01/02/07）：
 * 列表（含 subject_name）/新增（学科存在+同学科名称唯一）/修改（学科不可改；改名同步同名知识域）/删除（两道闸门：层级从下往上 + 路线引用）。
 */
@Service
@RequiredArgsConstructor
public class AdminStageServiceImpl implements AdminStageService {

    private final StageMapper stageMapper;
    private final SubjectMapper subjectMapper;
    private final CourseMapper courseMapper;
    private final KnowledgePointMapper knowledgePointMapper;
    private final RouteStageMapper routeStageMapper;
    private final RouteMapper routeMapper;
    private final OperLogServiceImpl operLogService;

    /**
     * B-B1-05 阶段列表（page 空=全量；含 subject_name 批量补齐避免 N+1）
     * @param query 筛选条件（subject_id/status/keyword/分页）
     * @return 分页阶段列表
     */
    @Override
    public PageResult<StageVo> list(StageQuery query) {
        QueryWrapper<Stage> wrapper = new QueryWrapper<Stage>()
                .eq("deleted", 0)
                .eq(query.getSubjectId() != null, "subject_id", query.getSubjectId())
                .eq(query.getStatus() != null, "status", query.getStatus())
                .like(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        "stage_name", (query.getKeyword() == null ? "" : query.getKeyword().trim()))
                .orderByDesc("update_time");
        boolean full = query.getPage() == null;
        Page<Stage> page = full
                ? new Page<>(1, Long.MAX_VALUE)
                : new Page<>(Math.max(query.getPage(), 1),
                        Math.min(Math.max(query.getPageSize() == null ? 10 : query.getPageSize(), 1), 100));
        Page<Stage> result = stageMapper.selectPage(page, wrapper);
        Map<Long, String> subjectNames = subjectNamesOf(result.getRecords());
        List<StageVo> list = result.getRecords().stream()
                .map(s -> toView(s, subjectNames.get(s.getSubjectId()))).toList();
        return new PageResult<>(list, result.getTotal(),
                full ? 1 : result.getCurrent(), full ? result.getTotal() : result.getSize());
    }

    /**
     * B-B1-06 阶段新增（subject_id 存在未删；(subject_id, stage_name) 唯一）
     * @param request 新增请求体
     * @param operator 当前操作人
     * @return 新建阶段（HTTP 201 由控制器包装）
     */
    @Transactional
    @Override
    public StageVo create(CreateStageDto request, AuthUser operator) {
        Subject subject = requireSubject(request.getSubjectId());
        requireNameFree(request.getSubjectId(), request.getStageName().trim(), null);
        Stage stage = new Stage();
        stage.setSubjectId(subject.getId());
        stage.setStageName(request.getStageName().trim());
        stage.setDescription(request.getDescription());
        stage.setStatus(ContentStatus.DRAFT);
        stage.setDeleted(0L);
        stage.setCreateUser(operator.userId());
        stage.setUpdateUser(operator.userId());
        stageMapper.insert(stage);
        operLogService.success("content", "stage_create",
                "{\"stage_name\":\"" + stage.getStageName() + "\"}", operator);
        return toView(stage, subject.getSubjectName());
    }

    /**
     * B-B1-07 阶段修改（字段选填；subject_id 不可改）
     * @param id 阶段 ID
     * @param request 修改请求体
     * @param operator 当前操作人
     * @return 修改后的阶段
     */
    @Transactional
    @Override
    public StageVo update(Long id, UpdateStageDto request, AuthUser operator) {
        Stage stage = requireStage(id);
        String oldName = stage.getStageName();
        boolean renamed = false;
        if (request.getStageName() != null && !request.getStageName().isBlank()) {
            String name = request.getStageName().trim();
            requireNameFree(stage.getSubjectId(), name, id);
            if (!name.equals(oldName)) {
                // 知识域同名约定（2026-12-26 拍板）：改名前先防撞同学科已有知识域
                long domainConflict = knowledgePointMapper.selectCount(new QueryWrapper<KnowledgePoint>()
                        .eq("subject_id", stage.getSubjectId()).eq("kp_level", 1)
                        .eq("kp_name", name).eq("deleted", 0));
                if (domainConflict > 0) {
                    throw new DuplicateException(ContentMessageConstant.DOMAIN_NAME_EXISTS);
                }
                renamed = true;
            }
            stage.setStageName(name);
        }
        if (request.getDescription() != null) {
            stage.setDescription(request.getDescription());
        }
        stage.setUpdateUser(operator.userId());
        stageMapper.updateById(stage);
        // 级联同步：同名知识域随阶段改名，保持守卫/级联/知识点池的同名约定不失配
        if (renamed) {
            KnowledgePoint domain = knowledgePointMapper.selectOne(new QueryWrapper<KnowledgePoint>()
                    .eq("subject_id", stage.getSubjectId()).eq("kp_level", 1)
                    .eq("kp_name", oldName).eq("deleted", 0).last("LIMIT 1"));
            if (domain != null) {
                domain.setKpName(stage.getStageName());
                domain.setUpdateUser(operator.userId());
                knowledgePointMapper.updateById(domain);
            }
        }
        operLogService.success("content", "stage_update", "{\"id\":" + id + "}", operator);
        return toView(stage, subjectNameOf(stage.getSubjectId()));
    }

    /**
     * B-B1-08 阶段删除（两道闸门：未删课程/同名知识域禁删、被任何路线引用禁删；题目引用不拦）
     * @param id 阶段 ID
     * @param confirm 二次确认标记（有非关键引用时须为 true）
     * @param operator 当前操作人
     * @return 删除结果（data 为空对象）
     */
    @Transactional
    @Override
    public Map<String, Object> delete(Long id, String confirm, AuthUser operator) {
        Stage stage = requireStage(id);
        // 层级闸门 1（从下往上）：未删除课程 / 同学科同名知识域（含其最小标签）
        long courses = courseMapper.selectCount(new QueryWrapper<Course>()
                .eq("stage_id", id).eq("deleted", 0));
        long domains = knowledgePointMapper.selectCount(new QueryWrapper<KnowledgePoint>()
                .eq("subject_id", stage.getSubjectId()).eq("kp_level", 1)
                .eq("kp_name", stage.getStageName()).eq("deleted", 0));
        if (courses > 0 || domains > 0) {
            StringBuilder msg = new StringBuilder("其下仍有 ");
            if (courses > 0) {
                msg.append(courses).append(" 门课程");
            }
            if (courses > 0 && domains > 0) {
                msg.append("、");
            }
            if (domains > 0) {
                msg.append(domains).append(" 个知识域");
            }
            msg.append("未删除，请先从下往上删除");
            throw new DeletionNotAllowedException(msg.toString());
        }
        // 闸门 2（2026-12-25 拍板）：被任何路线引用（不分状态），先调整路线编排
        List<RouteStage> refs = routeStageMapper.selectList(
                new QueryWrapper<RouteStage>().eq("stage_id", id));
        if (!refs.isEmpty()) {
            Set<Long> routeIds = refs.stream().map(RouteStage::getRouteId).collect(Collectors.toSet());
            long routes = routeMapper.selectCount(new QueryWrapper<Route>()
                    .in("id", routeIds).eq("deleted", 0));
            if (routes > 0) {
                throw new DeletionNotAllowedException(String.format(ContentMessageConstant.STAGE_REF_BY_ROUTES, routes));
            }
        }
        // 题目引用不拦（2026-12-25 拍板：仅最小标签保留题目闸门，逻辑互不交叉）
        doDelete(id, operator);
        return Map.of();
    }

    // ---- 内部工具 ----

    /**
     * 执行逻辑删除（A 类置本行 id）并留痕
     * @param id 阶段 ID
     * @param operator 当前操作人
     */
    private void doDelete(Long id, AuthUser operator) {
        Stage stage = requireStage(id);
        stage.setDeleted(stage.getId());
        stage.setUpdateUser(operator.userId());
        stageMapper.updateById(stage);
        operLogService.success("content", "stage_delete", "{\"id\":" + id + "}", operator);
    }

    /**
     * 按 ID 取阶段（不存在或已删抛 404 code=30001）
     * @param id 阶段 ID
     * @return 阶段实体
     */
    private Stage requireStage(Long id) {
        Stage stage = stageMapper.selectById(id);
        if (stage == null || (stage.getDeleted() != null && stage.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return stage;
    }

    /**
     * 按 ID 取学科（不存在或已删抛 404 code=30001）
     * @param subjectId 学科 ID
     * @return 学科实体
     */
    private Subject requireSubject(Long subjectId) {
        Subject subject = subjectMapper.selectById(subjectId);
        if (subject == null || (subject.getDeleted() != null && subject.getDeleted() != 0)) {
            throw new ResourceNotFoundException(ContentMessageConstant.SUBJECT_NOT_FOUND);
        }
        return subject;
    }

    /**
     * 名称唯一校验（同学科内 deleted=0 查重，排除自身）
     * @param subjectId 学科 ID
     * @param name 阶段名称
     * @param excludeId 排除的 ID（修改时传入）
     */
    private void requireNameFree(Long subjectId, String name, Long excludeId) {
        QueryWrapper<Stage> wrapper = new QueryWrapper<Stage>()
                .eq("subject_id", subjectId).eq("stage_name", name).eq("deleted", 0);
        if (excludeId != null) {
            wrapper.ne("id", excludeId);
        }
        if (stageMapper.selectCount(wrapper) > 0) {
            throw new DuplicateException(ContentMessageConstant.STAGE_NAME_EXISTS);
        }
    }

    /**
     * 批量取学科名称（列表避免 N+1）
     * @param stages 阶段列表
     * @return 学科 ID→名称映射
     */
    private Map<Long, String> subjectNamesOf(List<Stage> stages) {
        Set<Long> ids = stages.stream().map(Stage::getSubjectId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return subjectMapper.selectList(new QueryWrapper<Subject>().in("id", ids))
                .stream().collect(Collectors.toMap(Subject::getId, Subject::getSubjectName));
    }

    /**
     * 单个学科名称
     * @param subjectId 学科 ID
     * @return 学科名称
     */
    private String subjectNameOf(Long subjectId) {
        Subject subject = subjectMapper.selectById(subjectId);
        return subject == null ? null : subject.getSubjectName();
    }

    /**
     * 实体转视图
     * @param stage 阶段实体
     * @param subjectName 所属学科名称
     * @return 阶段视图
     */
    private StageVo toView(Stage stage, String subjectName) {
        return new StageVo(stage.getId(), stage.getSubjectId(), stage.getStageName(),
                stage.getDescription(), stage.getStatus(), subjectName,
                stage.getCreateUser(), stage.getUpdateUser(), stage.getDeleted(),
                stage.getCreateTime(), stage.getUpdateTime());
    }
}
