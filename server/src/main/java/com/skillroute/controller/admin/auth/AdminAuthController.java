package com.skillroute.controller.admin.auth;

import com.skillroute.common.R;
import com.skillroute.security.AuthUser;
import com.skillroute.service.auth.AdminAuthService;
import com.skillroute.service.auth.dto.AdminLoginResponse;
import com.skillroute.service.auth.dto.LoginRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * B 端系统认证（B12）：B-B12-01 登录 / B-B12-02 登出 / B-B12-03 当前用户与权限。
 */
@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private final AdminAuthService authService;

    public AdminAuthController(AdminAuthService authService) {
        this.authService = authService;
    }

    /** B-B12-01 后台登录（匿名，频控属批 1） */
    @PostMapping("/login")
    public R<AdminLoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return R.ok(authService.login(request));
    }

    /** B-B12-02 后台登出 */
    @PostMapping("/logout")
    public R<Map<String, Object>> logout(@AuthenticationPrincipal AuthUser user) {
        authService.logout(user);
        return R.ok(Map.of());
    }

    /** B-B12-03 当前用户与权限（菜单树 + 按钮权限码，前端渲染依据） */
    @GetMapping("/me")
    public R<AdminLoginResponse.Me> me(@AuthenticationPrincipal AuthUser user) {
        return R.ok(authService.me(user));
    }
}
