package com.skillroute.controller.student;

import com.skillroute.context.AuthUser;
import com.skillroute.enums.RouteJoinStatus;
import com.skillroute.domain.query.MyRouteQuery;
import com.skillroute.domain.vo.MyRouteVo;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.StudentRouteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端我的在学路线（C-A3-06，04 §3.3，仅本人）。
 */
@RestController
@RequestMapping("/api/student/my/routes")
@Slf4j
@Tag(name = "学员-我的路线")
@RequiredArgsConstructor
public class StudentMyRouteController {

    private final StudentRouteService routeService;

    /**
     * C-A3-06 在学路线列表（学员；退出记录一并返回，进度保留可回看）
     *
     * @param status 状态筛选（可空 1=在学/2=已退出，缺省=全部）
     * @param page 页码（从 1 起，默认 1）
     * @param pageSize 页大小（默认 10，上限 100）
     * @param user 当前登录学员
     * @return 统一响应（分页在学路线列表）
     */
    @GetMapping
    @Operation(summary = "我的在学路线")
    public R<PageResult<MyRouteVo>> list(
            @RequestParam(required = false) RouteJoinStatus status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize,
            @AuthenticationPrincipal AuthUser user) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(pageSize, 1), 100);
        log.info("C-A3-06 在学路线 status={} page={} student={}", status, safePage, user.userId());
        return R.ok(routeService.myRoutes(
                new MyRouteQuery(status, safePage, safeSize), user));
    }
}
