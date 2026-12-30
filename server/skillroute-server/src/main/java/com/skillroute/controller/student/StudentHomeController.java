package com.skillroute.controller.student;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.vo.HomeVo;
import com.skillroute.result.R;
import com.skillroute.service.StudentHomeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端首页聚合（C-A2-01，04 §3.2，匿名可调 FR-HOME-01~06）。
 */
@RestController
@RequestMapping("/api/student/home")
@Slf4j
@Tag(name = "学员-首页")
@RequiredArgsConstructor
public class StudentHomeController {

    private final StudentHomeService homeService;

    /**
     * C-A2-01 首页聚合（匿名可调；个性化区块登录态才返回数据，未登录统一 login_required）
     *
     * @param user 当前登录学员（访客为 null）
     * @return 统一响应（首页聚合数据）
     */
    @GetMapping
    @Operation(summary = "首页聚合（匿名可调）")
    public R<HomeVo> home(@AuthenticationPrincipal AuthUser user) {
        log.info("C-A2-01 首页聚合 anonymous={}", user == null);
        return R.ok(homeService.home(user));
    }
}
