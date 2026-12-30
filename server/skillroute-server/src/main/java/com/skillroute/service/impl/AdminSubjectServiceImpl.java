package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.CreateSubjectDto;
import com.skillroute.domain.dto.UpdateSubjectDto;
import com.skillroute.domain.entity.Stage;
import com.skillroute.domain.entity.Subject;
import com.skillroute.domain.query.SubjectQuery;
import com.skillroute.domain.vo.SubjectVo;
import com.skillroute.mapper.StageMapper;
import com.skillroute.mapper.SubjectMapper;
import com.skillroute.result.PageResult;
import com.skillroute.service.AdminSubjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import com.skillroute.constant.ContentMessageConstant;
import com.skillroute.constant.MessageConstant;
import com.skillroute.exception.DeletionNotAllowedException;
import com.skillroute.exception.DuplicateException;
import com.skillroute.exception.ResourceNotFoundException;

/**
 * B1 学科管理（B-B1-01~04，BR-CONT-01/02/07）：
 * 列表（分页/全量字典）/新增（名称唯一）/修改/删除（唯一闸门：有未删阶段禁删，从下往上）。
 */
@Service
@RequiredArgsConstructor
public class AdminSubjectServiceImpl implements AdminSubjectService {

    private final SubjectMapper subjectMapper;
    private final StageMapper stageMapper;
    private final OperLogServiceImpl operLogService;

    /**
     * B-B1-01 学科列表（page 空=全量字典；含全部状态、deleted=0）
     * @param query 筛选条件（status/keyword/分页）
     * @return 分页学科列表（全量时 page=1、pageSize=总数）
     */
    @Override
    public PageResult<SubjectVo> list(SubjectQuery query) {
        QueryWrapper<Subject> wrapper = new QueryWrapper<Subject>()
                .eq("deleted", 0)
                .eq(query.getStatus() != null && !query.getStatus().isBlank(), "status", query.getStatus())
                .like(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        "subject_name", (query.getKeyword() == null ? "" : query.getKeyword().trim()))
                .orderByDesc("update_time");
        boolean full = query.getPage() == null;
        Page<Subject> page = full
                ? new Page<>(1, Long.MAX_VALUE)
                : new Page<>(Math.max(query.getPage(), 1),
                        Math.min(Math.max(query.getPageSize() == null ? 10 : query.getPageSize(), 1), 100));
        Page<Subject> result = subjectMapper.selectPage(page, wrapper);
        List<SubjectVo> list = result.getRecords().stream().map(this::toView).toList();
        return new PageResult<>(list, result.getTotal(),
                full ? 1 : result.getCurrent(), full ? result.getTotal() : result.getSize());
    }

    /**
     * B-B1-02 学科新增（subject_name 全局唯一，已删重建口径 deleted=0 查重）
     * @param request 新增请求体
     * @param operator 当前操作人
     * @return 新建学科（HTTP 201 由控制器包装）
     */
    @Transactional
    @Override
    public SubjectVo create(CreateSubjectDto request, AuthUser operator) {
        requireNameFree(request.getSubjectName().trim(), null);
        Subject subject = new Subject();
        subject.setSubjectName(request.getSubjectName().trim());
        subject.setDescription(request.getDescription());
        subject.setStatus(request.getStatus() == null || request.getStatus().isBlank()
                ? "draft" : request.getStatus());
        subject.setDeleted(0L);
        subject.setCreateUser(operator.userId());
        subject.setUpdateUser(operator.userId());
        subjectMapper.insert(subject);
        operLogService.success("content", "subject_create",
                "{\"subject_name\":\"" + subject.getSubjectName() + "\"}", operator);
        return toView(subject);
    }

    /**
     * B-B1-03 学科修改（字段选填合并；改名唯一校验；状态不在此改）
     * @param id 学科 ID
     * @param request 修改请求体
     * @param operator 当前操作人
     * @return 修改后的学科
     */
    @Transactional
    @Override
    public SubjectVo update(Long id, UpdateSubjectDto request, AuthUser operator) {
        Subject subject = requireSubject(id);
        if (request.getSubjectName() != null && !request.getSubjectName().isBlank()) {
            String name = request.getSubjectName().trim();
            requireNameFree(name, id);
            subject.setSubjectName(name);
        }
        if (request.getDescription() != null) {
            subject.setDescription(request.getDescription());
        }
        subject.setUpdateUser(operator.userId());
        subjectMapper.updateById(subject);
        operLogService.success("content", "subject_update", "{\"id\":" + id + "}", operator);
        return toView(subject);
    }

    /**
     * B-B1-04 学科删除（A 类逻辑删除置本行 id；从下往上：有未删阶段禁删，03 §4.2）
     * @param id 学科 ID
     * @param confirm 二次确认标记（有非关键引用时须为 true）
     * @param operator 当前操作人
     * @return 删除结果（data 为空对象）
     */
    @Transactional
    @Override
    public Map<String, Object> delete(Long id, String confirm, AuthUser operator) {
        Subject subject = requireSubject(id);
        // 唯一闸门（2026-12-25 拍板）：层级从下往上——其下存在未删除阶段时先删阶段
        long stages = stageMapper.selectCount(new QueryWrapper<Stage>()
                .eq("subject_id", id).eq("deleted", 0));
        if (stages > 0) {
            throw new DeletionNotAllowedException(String.format(ContentMessageConstant.SUBJECT_HAS_STAGES, stages));
        }
        subject.setDeleted(subject.getId());
        subject.setUpdateUser(operator.userId());
        subjectMapper.updateById(subject);
        operLogService.success("content", "subject_delete", "{\"id\":" + id + "}", operator);
        return Map.of();
    }

    // ---- 内部工具 ----

    /**
     * 按 ID 取学科（不存在或已删抛 404 code=30001）
     * @param id 学科 ID
     * @return 学科实体
     */
    private Subject requireSubject(Long id) {
        Subject subject = subjectMapper.selectById(id);
        if (subject == null || (subject.getDeleted() != null && subject.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return subject;
    }

    /**
     * 名称唯一校验（deleted=0 查重，排除自身）
     * @param name 学科名称
     * @param excludeId 排除的 ID（修改时传入）
     */
    private void requireNameFree(String name, Long excludeId) {
        QueryWrapper<Subject> wrapper = new QueryWrapper<Subject>()
                .eq("subject_name", name).eq("deleted", 0);
        if (excludeId != null) {
            wrapper.ne("id", excludeId);
        }
        if (subjectMapper.selectCount(wrapper) > 0) {
            throw new DuplicateException(ContentMessageConstant.SUBJECT_NAME_EXISTS);
        }
    }

    /**
     * 实体转视图
     * @param subject 学科实体
     * @return 学科视图
     */
    private SubjectVo toView(Subject subject) {
        return new SubjectVo(subject.getId(), subject.getSubjectName(), subject.getDescription(),
                subject.getStatus(), subject.getCreateUser(), subject.getUpdateUser(),
                subject.getDeleted(), subject.getCreateTime(), subject.getUpdateTime());
    }
}
