package com.skillroute.controller.student.auth;

import com.skillroute.common.R;
import com.skillroute.security.AuthUser;
import com.skillroute.service.auth.StudentAuthService;
import com.skillroute.service.auth.dto.LoginRequest;
import com.skillroute.service.auth.dto.StudentLoginResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * C 端账号认证（A1）：C-A1-02 登录 / C-A1-03 登出。
 * 注册与找回密码（C-A1-01/08/09）随阶段 2 批 1 补齐。
 */
@RestController
@RequestMapping("/api/student/auth")
public class StudentAuthController {

    private final StudentAuthService authService;

    public StudentAuthController(StudentAuthService authService) {
        this.authService = authService;
    }

    /** C-A1-02 登录（匿名，IP+账号频控属批 1） */
    @PostMapping("/login")
    public R<StudentLoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return R.ok(authService.login(request));
    }

    /** C-A1-03 登出（学员；重复登出幂等成功） */
    @PostMapping("/logout")
    public R<Map<String, Object>> logout(@AuthenticationPrincipal AuthUser user) {
        authService.logout(user);
        return R.ok(Map.of());
    }
}
