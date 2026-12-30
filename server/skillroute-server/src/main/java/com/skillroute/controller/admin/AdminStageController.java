package com.skillroute.controller.admin;

import com.skillroute.annotation.RequirePermission;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.ContentStatus;
import com.skillroute.domain.dto.CreateStageDto;
import com.skillroute.domain.dto.UpdateStageDto;
import com.skillroute.domain.query.StageQuery;
import com.skillroute.domain.vo.StageVo;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.AdminStageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * B1 阶段管理（B-B1-05~08，04 §4.1）。
 */
@RestController
@RequestMapping("/api/admin/stages")
@Slf4j
@Tag(name = "内容管理-阶段")
@RequiredArgsConstructor
public class AdminStageController {

    private final AdminStageService stageService;

    /**
     * B-B1-05 阶段列表（不传 page=全量；含 subject_name）
     *
     * @param subjectId 所属学科筛选（可空）
     * @param status 状态筛选（可空）
     * @param keyword 关键词（可空，匹配 stage_name）
     * @param page 页码（从 1 起；不传=全量）
     * @param pageSize 页大小（默认 10，上限 100）
     * @return 统一响应（分页/全量阶段列表）
     */
    @GetMapping
    @Operation(summary = "阶段列表查询")
    public R<PageResult<StageVo>> list(
            @RequestParam(value = "subject_id", required = false) Long subjectId,
            @RequestParam(required = false) ContentStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long pageSize) {
        log.info("B-B1-05 阶段列表 subjectId={} status={} keyword={} page={}",
                subjectId, status, keyword, page);
        return R.ok(stageService.list(new StageQuery(subjectId, status, keyword, page, pageSize)));
    }

    /**
     * B-B1-06 阶段新增（201）
     *
     * @param request 新增请求体（subject_id 必填、同学科内名称唯一）
     * @param operator 当前操作人
     * @return 统一响应（新建阶段，HTTP 201）
     */
    @PostMapping
    @RequirePermission("content:create")
    @Operation(summary = "新增阶段")
    public ResponseEntity<R<StageVo>> create(
            @Valid @RequestBody CreateStageDto request,
            @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-06 阶段新增 stage_name={} operator={}",
                request.getStageName(), operator.username());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(R.ok(stageService.create(request, operator)));
    }

    /**
     * B-B1-07 阶段修改（subject_id 不可改）
     *
     * @param id 待修改的阶段 ID
     * @param request 修改请求体（字段选填）
     * @param operator 当前操作人
     * @return 统一响应（修改后的阶段）
     */
    @PutMapping("/{id}")
    @RequirePermission("content:update")
    @Operation(summary = "修改阶段")
    public R<StageVo> update(@PathVariable Long id,
                             @Valid @RequestBody UpdateStageDto request,
                             @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-07 阶段修改 id={} operator={}", id, operator.username());
        return R.ok(stageService.update(id, request, operator));
    }

    /**
     * B-B1-08 阶段删除（已上架题目/已发布路线禁删；非关键需 confirm=true）
     *
     * @param id 待删除的阶段 ID
     * @param confirm 二次确认标记（有非关键引用时须为 true）
     * @param operator 当前操作人
     * @return 统一响应（删除结果，data 为空对象）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("content:delete")
    @Operation(summary = "删除阶段")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @RequestParam(required = false) String confirm,
                                         @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-08 阶段删除 id={} confirm={} operator={}", id, confirm, operator.username());
        return R.ok(stageService.delete(id, confirm, operator));
    }
}
