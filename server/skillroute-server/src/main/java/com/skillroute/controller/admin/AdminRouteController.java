package com.skillroute.controller.admin;

import com.skillroute.annotation.RequirePermission;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.ContentStatus;
import com.skillroute.domain.dto.CreateRouteDto;
import com.skillroute.domain.dto.UpdateRouteDto;
import com.skillroute.domain.query.RouteQuery;
import com.skillroute.domain.vo.RouteDetailVo;
import com.skillroute.domain.vo.RouteVo;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.AdminRouteService;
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
 * B1 路线管理（B-B1-18~22，04 §4.1）。
 */
@RestController
@RequestMapping("/api/admin/routes")
@Slf4j
@Tag(name = "内容管理-路线")
@RequiredArgsConstructor
public class AdminRouteController {

    private final AdminRouteService routeService;

    /**
     * B-B1-18 路线列表（含 stage_count/student_count 计算字段）
     *
     * @param status 状态筛选（可空）
     * @param keyword 关键词（可空，匹配 route_name）
     * @param page 页码（从 1 起，默认 1）
     * @param pageSize 页大小（默认 10，上限 100）
     * @return 统一响应（分页路线列表）
     */
    @GetMapping
    @Operation(summary = "路线列表查询")
    public R<PageResult<RouteVo>> list(
            @RequestParam(required = false) ContentStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(pageSize, 1), 100);
        log.info("B-B1-18 路线列表 status={} keyword={} page={} pageSize={}",
                status, keyword, safePage, safeSize);
        return R.ok(routeService.list(new RouteQuery(status, keyword, safePage, safeSize)));
    }

    /**
     * B-B1-19 路线详情（stages 编排按 sort_order，含课程摘要）
     *
     * @param id 路线 ID
     * @return 统一响应（路线详情）
     */
    @GetMapping("/{id}")
    @Operation(summary = "路线详情查询")
    public R<RouteDetailVo> detail(@PathVariable Long id) {
        log.info("B-B1-19 路线详情 id={}", id);
        return R.ok(routeService.detail(id));
    }

    /**
     * B-B1-20 路线新增（201）
     *
     * @param request 新增请求体（stages 编排必填）
     * @param operator 当前操作人
     * @return 统一响应（新建路线详情，HTTP 201）
     */
    @PostMapping
    @RequirePermission("content:create")
    @Operation(summary = "新增路线")
    public ResponseEntity<R<RouteDetailVo>> create(
            @Valid @RequestBody CreateRouteDto request,
            @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-20 路线新增 route_name={} stageCount={} operator={}",
                request.getRouteName(), request.getStages().size(), operator.username());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(R.ok(routeService.create(request, operator)));
    }

    /**
     * B-B1-21 路线修改（stages 传入=全量覆盖编排）
     *
     * @param id 待修改的路线 ID
     * @param request 修改请求体（字段选填）
     * @param operator 当前操作人
     * @return 统一响应（修改后的路线详情）
     */
    @PutMapping("/{id}")
    @RequirePermission("content:update")
    @Operation(summary = "修改路线")
    public R<RouteDetailVo> update(@PathVariable Long id,
                                   @Valid @RequestBody UpdateRouteDto request,
                                   @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-21 路线修改 id={} operator={}", id, operator.username());
        return R.ok(routeService.update(id, request, operator));
    }

    /**
     * B-B1-22 路线删除（在学学员引用需 confirm=true）
     *
     * @param id 待删除的路线 ID
     * @param confirm 二次确认标记（有在学学员时须为 true）
     * @param operator 当前操作人
     * @return 统一响应（删除结果，data 为空对象）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("content:delete")
    @Operation(summary = "删除路线")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @RequestParam(required = false) String confirm,
                                         @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-22 路线删除 id={} confirm={} operator={}", id, confirm, operator.username());
        return R.ok(routeService.delete(id, confirm, operator));
    }
}
