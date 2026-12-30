package com.skillroute.controller.student;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.query.StudentRouteQuery;
import com.skillroute.domain.vo.RouteJoinVo;
import com.skillroute.domain.vo.StudentRouteDetailVo;
import com.skillroute.domain.vo.StudentRouteVo;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.StudentRouteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端学习路线（C-A3-01/02/04/05，04 §3.3；01/02 匿名可调）。
 */
@RestController
@RequestMapping("/api/student/routes")
@Slf4j
@Tag(name = "学员-学习路线")
@RequiredArgsConstructor
public class StudentRouteController {

    private final StudentRouteService routeService;

    /**
     * C-A3-01 路线列表（匿名可调，仅 published）
     *
     * @param subjectId 学科筛选（可空）
     * @param keyword 关键词（可空，匹配路线名）
     * @param page 页码（从 1 起，默认 1）
     * @param pageSize 页大小（默认 10，上限 100）
     * @return 统一响应（分页路线卡片）
     */
    @GetMapping
    @Operation(summary = "路线列表（匿名可调）")
    public R<PageResult<StudentRouteVo>> list(
            @RequestParam(value = "subject_id", required = false) Long subjectId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(pageSize, 1), 100);
        log.info("C-A3-01 路线列表 subjectId={} keyword={} page={}", subjectId, keyword, safePage);
        return R.ok(routeService.listRoutes(
                new StudentRouteQuery(subjectId, keyword, safePage, safeSize)));
    }

    /**
     * C-A3-02 路线详情（匿名可调；登录态附本人进度与加入状态）
     *
     * @param id 路线 ID
     * @param user 当前登录学员（访客为 null）
     * @return 统一响应（路线详情）
     */
    @GetMapping("/{id}")
    @Operation(summary = "路线详情（匿名可调）")
    public R<StudentRouteDetailVo> detail(@PathVariable Long id,
                                          @AuthenticationPrincipal AuthUser user) {
        log.info("C-A3-02 路线详情 id={} anonymous={}", id, user == null);
        return R.ok(routeService.routeDetail(id, user));
    }

    /**
     * C-A3-04 加入路线（学员；仅 published 可加入，幂等）
     *
     * @param id 路线 ID
     * @param user 当前登录学员
     * @return 统一响应（在学关系主体）
     */
    @PostMapping("/{id}/join")
    @Operation(summary = "加入路线")
    public R<RouteJoinVo> join(@PathVariable Long id,
                               @AuthenticationPrincipal AuthUser user) {
        log.info("C-A3-04 加入路线 id={} student={}", id, user.userId());
        return R.ok(routeService.join(id, user));
    }

    /**
     * C-A3-05 退出路线（学员；进度保留，重复退出幂等）
     *
     * @param id 路线 ID
     * @param user 当前登录学员
     * @return 统一响应（在学关系主体）
     */
    @PostMapping("/{id}/exit")
    @Operation(summary = "退出路线")
    public R<RouteJoinVo> exit(@PathVariable Long id,
                               @AuthenticationPrincipal AuthUser user) {
        log.info("C-A3-05 退出路线 id={} student={}", id, user.userId());
        return R.ok(routeService.exit(id, user));
    }
}
