package com.skillroute.controller.admin;

import com.skillroute.annotation.RequirePermission;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.ContentStatus;
import com.skillroute.domain.dto.CreateKnowledgePointDto;
import com.skillroute.domain.dto.UpdateKnowledgePointDto;
import com.skillroute.domain.query.KnowledgePointQuery;
import com.skillroute.domain.vo.KnowledgePointVo;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.AdminKnowledgePointService;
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
 * B1 知识点管理（B-B1-14~17，04 §4.1，DQ-6 两级挂学科）。
 */
@RestController
@RequestMapping("/api/admin/knowledge-points")
@Slf4j
@Tag(name = "内容管理-知识点")
@RequiredArgsConstructor
public class AdminKnowledgePointController {

    private final AdminKnowledgePointService knowledgePointService;

    /**
     * B-B1-14 知识点列表/树（subject_id 必填；不传 page=全量两级平铺）
     *
     * @param subjectId 所属学科 ID（必填）
     * @param status 状态筛选（可空）
     * @param keyword 关键词（可空，匹配 kp_name）
     * @param page 页码（从 1 起；不传=全量）
     * @param pageSize 页大小（默认 10，上限 100）
     * @return 统一响应（分页/全量知识点列表，前端按 parent_id 组树）
     */
    @GetMapping
    @Operation(summary = "知识点列表查询")
    public R<PageResult<KnowledgePointVo>> list(
            @RequestParam(value = "subject_id", required = false) Long subjectId,
            @RequestParam(required = false) ContentStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long pageSize) {
        log.info("B-B1-14 知识点列表 subjectId={} status={} keyword={} page={}",
                subjectId, status, keyword, page);
        return R.ok(knowledgePointService.list(
                new KnowledgePointQuery(subjectId, status, keyword, page, pageSize)));
    }

    /**
     * B-B1-15 知识点新增（201；一级 parent_id=0，二级须同学科一级点）
     *
     * @param request 新增请求体
     * @param operator 当前操作人
     * @return 统一响应（新建知识点，HTTP 201）
     */
    @PostMapping
    @RequirePermission("content:create")
    @Operation(summary = "新增知识点")
    public ResponseEntity<R<KnowledgePointVo>> create(
            @Valid @RequestBody CreateKnowledgePointDto request,
            @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-15 知识点新增 kp_name={} level={} operator={}",
                request.getKpName(), request.getKpLevel(), operator.username());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(R.ok(knowledgePointService.create(request, operator)));
    }

    /**
     * B-B1-16 知识点修改（层级与学科不可改）
     *
     * @param id 待修改的知识点 ID
     * @param request 修改请求体（字段选填）
     * @param operator 当前操作人
     * @return 统一响应（修改后的知识点）
     */
    @PutMapping("/{id}")
    @RequirePermission("content:update")
    @Operation(summary = "修改知识点")
    public R<KnowledgePointVo> update(@PathVariable Long id,
                                      @Valid @RequestBody UpdateKnowledgePointDto request,
                                      @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-16 知识点修改 id={} operator={}", id, operator.username());
        return R.ok(knowledgePointService.update(id, request, operator));
    }

    /**
     * B-B1-17 知识点删除（一级点须无子级；已上架题目禁删；非关键需 confirm=true）
     *
     * @param id 待删除的知识点 ID
     * @param confirm 二次确认标记（有非关键引用时须为 true）
     * @param operator 当前操作人
     * @return 统一响应（删除结果，data 为空对象）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("content:delete")
    @Operation(summary = "删除知识点")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @RequestParam(required = false) String confirm,
                                         @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-17 知识点删除 id={} confirm={} operator={}", id, confirm, operator.username());
        return R.ok(knowledgePointService.delete(id, confirm, operator));
    }
}
