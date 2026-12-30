package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.CreateKnowledgePointDto;
import com.skillroute.domain.dto.UpdateKnowledgePointDto;
import com.skillroute.domain.entity.KnowledgePoint;
import com.skillroute.domain.entity.QuestionKnowledgeRel;
import com.skillroute.domain.entity.QuestionVersion;
import com.skillroute.domain.entity.Stage;
import com.skillroute.domain.entity.Subject;
import com.skillroute.domain.query.KnowledgePointQuery;
import com.skillroute.domain.vo.KnowledgePointVo;
import com.skillroute.mapper.KnowledgePointMapper;
import com.skillroute.mapper.QuestionKnowledgeRelMapper;
import com.skillroute.mapper.QuestionVersionMapper;
import com.skillroute.mapper.StageMapper;
import com.skillroute.mapper.SubjectMapper;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.AdminKnowledgePointService;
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
import com.skillroute.exception.ValidationException;

/**
 * B1 知识点管理（B-B1-14~17，BR-CONT-01/02/07）：
 * 列表（平铺两级，前端组树）/新增（两级约束）/修改（层级学科不可改）/删除（域=子级闸门；标签=题目引用闸门）。
 */
@Service
@RequiredArgsConstructor
public class AdminKnowledgePointServiceImpl implements AdminKnowledgePointService {

    private final KnowledgePointMapper knowledgePointMapper;
    private final SubjectMapper subjectMapper;
    private final StageMapper stageMapper;
    private final QuestionVersionMapper questionVersionMapper;
    private final QuestionKnowledgeRelMapper questionKnowledgeRelMapper;
    private final OperLogServiceImpl operLogService;

    /**
     * B-B1-14 知识点列表（subject_id 必填；page 空=全量两级平铺）
     * @param query 筛选条件（subject_id 必填/status/keyword/分页）
     * @return 分页或全量知识点列表
     */
    @Override
    public PageResult<KnowledgePointVo> list(KnowledgePointQuery query) {
        if (query.getSubjectId() == null) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("subject_id", ContentMessageConstant.SUBJECT_ID_REQUIRED)));
        }
        QueryWrapper<KnowledgePoint> wrapper = new QueryWrapper<KnowledgePoint>()
                .eq("deleted", 0)
                .eq("subject_id", query.getSubjectId())
                .eq(query.getStatus() != null && !query.getStatus().isBlank(), "status", query.getStatus())
                .like(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        "kp_name", (query.getKeyword() == null ? "" : query.getKeyword().trim()))
                .orderByDesc("update_time");
        boolean full = query.getPage() == null;
        Page<KnowledgePoint> page = full
                ? new Page<>(1, Long.MAX_VALUE)
                : new Page<>(Math.max(query.getPage(), 1),
                        Math.min(Math.max(query.getPageSize() == null ? 10 : query.getPageSize(), 1), 100));
        Page<KnowledgePoint> result = knowledgePointMapper.selectPage(page, wrapper);
        List<KnowledgePointVo> list = result.getRecords().stream().map(this::toView).toList();
        return new PageResult<>(list, result.getTotal(),
                full ? 1 : result.getCurrent(), full ? result.getTotal() : result.getSize());
    }

    /**
     * B-B1-15 知识点新增（kp_level=1 → parent_id=0；kp_level=2 → 父级须同学科一级点）
     * @param request 新增请求体
     * @param operator 当前操作人
     * @return 新建知识点（HTTP 201 由控制器包装）
     */
    @Transactional
    @Override
    public KnowledgePointVo create(CreateKnowledgePointDto request, AuthUser operator) {
        Subject subject = requireSubject(request.getSubjectId());
        Long parentId = resolveParent(request, subject);
        // 同名约定源头校验（2026-12-27 拍板）：一级知识域名须与同学科某未删阶段名精确一致
        if (request.getKpLevel() != null && request.getKpLevel() == 1) {
            long stageMatch = stageMapper.selectCount(new QueryWrapper<Stage>()
                    .eq("subject_id", subject.getId())
                    .eq("stage_name", request.getKpName().trim())
                    .eq("deleted", 0));
            if (stageMatch == 0) {
                throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("kp_name", ContentMessageConstant.KP_NAME_STAGE_MATCH)));
            }
        }
        requireNameFree(subject.getId(), parentId, request.getKpName().trim(), null);
        KnowledgePoint kp = new KnowledgePoint();
        kp.setSubjectId(subject.getId());
        kp.setParentId(parentId);
        kp.setKpLevel(request.getKpLevel());
        kp.setKpName(request.getKpName().trim());
        kp.setDescription(request.getDescription());
        kp.setStatus("draft");
        kp.setDeleted(0L);
        kp.setCreateUser(operator.userId());
        kp.setUpdateUser(operator.userId());
        knowledgePointMapper.insert(kp);
        operLogService.success("content", "knowledge_point_create",
                "{\"kp_name\":\"" + kp.getKpName() + "\"}", operator);
        return toView(kp);
    }

    /**
     * B-B1-16 知识点修改（kp_name/description/status 选填；层级与学科不可改）
     * @param id 知识点 ID
     * @param request 修改请求体
     * @param operator 当前操作人
     * @return 修改后的知识点
     */
    @Transactional
    @Override
    public KnowledgePointVo update(Long id, UpdateKnowledgePointDto request, AuthUser operator) {
        KnowledgePoint kp = requireKnowledgePoint(id);
        if (request.getKpName() != null && !request.getKpName().isBlank()) {
            String name = request.getKpName().trim();
            requireNameFree(kp.getSubjectId(), kp.getParentId(), name, id);
            // 选 A（2026-12-27 拍板）：一级知识域改名同步修改对应阶段名，保持同名约定；直接改 stage 行不触发阶段侧级联，无循环
            if (kp.getKpLevel() != null && kp.getKpLevel() == 1 && !name.equals(kp.getKpName())) {
                Stage stage = stageMapper.selectOne(new QueryWrapper<Stage>()
                        .eq("subject_id", kp.getSubjectId())
                        .eq("stage_name", kp.getKpName()).eq("deleted", 0).last("LIMIT 1"));
                if (stage != null) {
                    long stageDup = stageMapper.selectCount(new QueryWrapper<Stage>()
                            .eq("subject_id", kp.getSubjectId())
                            .eq("stage_name", name).eq("deleted", 0)
                            .ne("id", stage.getId()));
                    if (stageDup > 0) {
                        throw new DuplicateException(ContentMessageConstant.STAGE_NAME_EXISTS);
                    }
                    stage.setStageName(name);
                    stage.setUpdateUser(operator.userId());
                    stageMapper.updateById(stage);
                }
                // 历史失配（无同名阶段）：仅改域名，宽容容错
            }
            kp.setKpName(name);
        }
        if (request.getDescription() != null) {
            kp.setDescription(request.getDescription());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            kp.setStatus(request.getStatus());
        }
        kp.setUpdateUser(operator.userId());
        knowledgePointMapper.updateById(kp);
        operLogService.success("content", "knowledge_point_update", "{\"id\":" + id + "}", operator);
        return toView(kp);
    }

    /**
     * B-B1-17 知识点删除（2026-12-25 拍板：知识域=有未删子级禁删；最小标签=被任何状态题目引用禁删；确认即删）
     * @param id 知识点 ID
     * @param confirm 二次确认标记（有非关键引用时须为 true）
     * @param operator 当前操作人
     * @return 删除结果（data 为空对象）
     */
    @Transactional
    @Override
    public Map<String, Object> delete(Long id, String confirm, AuthUser operator) {
        KnowledgePoint kp = requireKnowledgePoint(id);
        if (kp.getKpLevel() != null && kp.getKpLevel() == 1) {
            // 知识域唯一闸门（2026-12-25 拍板）：其下有未删最小标签禁删
            long children = knowledgePointMapper.selectCount(new QueryWrapper<KnowledgePoint>()
                    .eq("parent_id", id).eq("deleted", 0));
            if (children > 0) {
                throw new DeletionNotAllowedException(String.format(ContentMessageConstant.KP_CHILDREN_EXIST, children));
            }
        } else {
            // 最小标签唯一闸门（2026-12-25 拍板）：被任何状态题目引用禁删
            List<QuestionKnowledgeRel> qkRels = questionKnowledgeRelMapper.selectList(
                    new QueryWrapper<QuestionKnowledgeRel>().eq("knowledge_point_id", id));
            if (!qkRels.isEmpty()) {
                Set<Long> versionIds = qkRels.stream()
                        .map(QuestionKnowledgeRel::getQuestionVersionId).collect(Collectors.toSet());
                List<QuestionVersion> versions = questionVersionMapper.selectList(
                        new QueryWrapper<QuestionVersion>()
                                .in("id", versionIds).eq("deleted", 0));
                long questions = versions.stream().map(QuestionVersion::getQuestionId)
                        .distinct().count();
                if (questions > 0) {
                    throw new DeletionNotAllowedException(String.format(ContentMessageConstant.KP_REF_BY_QUESTIONS, questions));
                }
            }
        }
        // 其余引用（课程关联/模板范围）不拦：确认即删（confirm 向后兼容）
        kp.setDeleted(kp.getId());
        kp.setUpdateUser(operator.userId());
        knowledgePointMapper.updateById(kp);
        operLogService.success("content", "knowledge_point_delete", "{\"id\":" + id + "}", operator);
        return Map.of();
    }

    // ---- 内部工具 ----

    /**
     * 解析父级：一级点强制 parent_id=0；二级点须为同学科一级点（03 §4.4）
     * @param request 新增请求体
     * @param subject 所属学科
     * @return 落库的 parent_id
     */
    private Long resolveParent(CreateKnowledgePointDto request, Subject subject) {
        if (request.getKpLevel() == 1) {
            return 0L;
        }
        if (request.getParentId() == null || request.getParentId() == 0) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("parent_id", ContentMessageConstant.KP_PARENT_REQUIRED)));
        }
        KnowledgePoint parent = requireKnowledgePoint(request.getParentId());
        if (parent.getKpLevel() == null || parent.getKpLevel() != 1) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("parent_id", ContentMessageConstant.KP_PARENT_LEVEL1)));
        }
        if (!subject.getId().equals(parent.getSubjectId())) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("parent_id", ContentMessageConstant.KP_PARENT_SUBJECT)));
        }
        return parent.getId();
    }

    /**
     * 按 ID 取知识点（不存在或已删抛 404 code=30001）
     * @param id 知识点 ID
     * @return 知识点实体
     */
    private KnowledgePoint requireKnowledgePoint(Long id) {
        KnowledgePoint kp = knowledgePointMapper.selectById(id);
        if (kp == null || (kp.getDeleted() != null && kp.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return kp;
    }

    /**
     * 按 ID 取学科（不存在或已删抛 404）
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
     * 名称唯一校验（同学科同父级 deleted=0 查重，排除自身）
     * @param subjectId 学科 ID
     * @param parentId 父级 ID
     * @param name 知识点名称
     * @param excludeId 排除的 ID
     */
    private void requireNameFree(Long subjectId, Long parentId, String name, Long excludeId) {
        QueryWrapper<KnowledgePoint> wrapper = new QueryWrapper<KnowledgePoint>()
                .eq("subject_id", subjectId).eq("parent_id", parentId)
                .eq("kp_name", name).eq("deleted", 0);
        if (excludeId != null) {
            wrapper.ne("id", excludeId);
        }
        if (knowledgePointMapper.selectCount(wrapper) > 0) {
            throw new DuplicateException(ContentMessageConstant.KP_SIBLING_NAME_EXISTS);
        }
    }

    /**
     * 实体转视图
     * @param kp 知识点实体
     * @return 知识点视图
     */
    private KnowledgePointVo toView(KnowledgePoint kp) {
        return new KnowledgePointVo(kp.getId(), kp.getSubjectId(), kp.getParentId(), kp.getKpLevel(),
                kp.getKpName(), kp.getDescription(), kp.getStatus(), kp.getCreateUser(),
                kp.getUpdateUser(), kp.getDeleted(), kp.getCreateTime(), kp.getUpdateTime());
    }
}
