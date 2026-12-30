package com.skillroute.controller.admin;

import com.skillroute.annotation.RequirePermission;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.ContentStatus;
import com.skillroute.domain.dto.CreateSubjectDto;
import com.skillroute.domain.dto.UpdateSubjectDto;
import com.skillroute.domain.query.SubjectQuery;
import com.skillroute.domain.vo.SubjectVo;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.AdminSubjectService;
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
 * B1 学科管理（B-B1-01~04，04 §4.1）。
 */
@RestController
@RequestMapping("/api/admin/subjects")
@Slf4j
@Tag(name = "内容管理-学科")
@RequiredArgsConstructor
public class AdminSubjectController {

    private final AdminSubjectService subjectService;

    /**
     * B-B1-01 学科列表（不传 page=全量字典）
     *
     * @param status 状态筛选（可空）
     * @param keyword 关键词（可空，匹配 subject_name）
     * @param page 页码（从 1 起；不传=全量）
     * @param pageSize 页大小（默认 10，上限 100）
     * @return 统一响应（分页/全量学科列表）
     */
    @GetMapping
    @Operation(summary = "学科列表查询")
    public R<PageResult<SubjectVo>> list(
            @RequestParam(required = false) ContentStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long pageSize) {
        log.info("B-B1-01 学科列表 status={} keyword={} page={}", status, keyword, page);
        return R.ok(subjectService.list(new SubjectQuery(status, keyword, page, pageSize)));
    }

    /**
     * B-B1-02 学科新增（201）
     *
     * @param request 新增请求体（subject_name 唯一）
     * @param operator 当前操作人
     * @return 统一响应（新建学科，HTTP 201）
     */
    @PostMapping
    @RequirePermission("content:create")
    @Operation(summary = "新增学科")
    public ResponseEntity<R<SubjectVo>> create(
            @Valid @RequestBody CreateSubjectDto request,
            @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-02 学科新增 subject_name={} operator={}",
                request.getSubjectName(), operator.username());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(R.ok(subjectService.create(request, operator)));
    }

    /**
     * B-B1-03 学科修改（状态变更另走 B-B1-23）
     *
     * @param id 待修改的学科 ID
     * @param request 修改请求体（字段选填）
     * @param operator 当前操作人
     * @return 统一响应（修改后的学科）
     */
    @PutMapping("/{id}")
    @RequirePermission("content:update")
    @Operation(summary = "修改学科")
    public R<SubjectVo> update(@PathVariable Long id,
                               @Valid @RequestBody UpdateSubjectDto request,
                               @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-03 学科修改 id={} operator={}", id, operator.username());
        return R.ok(subjectService.update(id, request, operator));
    }

    /**
     * B-B1-04 学科删除（关键引用禁删 409；非关键需 confirm=true）
     *
     * @param id 待删除的学科 ID
     * @param confirm 二次确认标记（有非关键引用时须为 true）
     * @param operator 当前操作人
     * @return 统一响应（删除结果，data 为空对象）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("content:delete")
    @Operation(summary = "删除学科")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @RequestParam(required = false) String confirm,
                                         @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-04 学科删除 id={} confirm={} operator={}", id, confirm, operator.username());
        return R.ok(subjectService.delete(id, confirm, operator));
    }
}
