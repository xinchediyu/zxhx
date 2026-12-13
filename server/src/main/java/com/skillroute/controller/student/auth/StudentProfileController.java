package com.skillroute.controller.student.auth;

import com.skillroute.common.R;
import com.skillroute.security.AuthUser;
import com.skillroute.service.auth.StudentAuthService;
import com.skillroute.service.auth.dto.StudentLoginResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端个人中心（A1）：C-A1-04 当前用户信息。
 * 修改个人信息/头像/密码（C-A1-05~07）随阶段 2 批 1 补齐。
 */
@RestController
@RequestMapping("/api/student")
public class StudentProfileController {

    private final StudentAuthService authService;

    public StudentProfileController(StudentAuthService authService) {
        this.authService = authService;
    }

    /** C-A1-04 当前用户信息（学员） */
    @GetMapping("/profile")
    public R<StudentLoginResponse.Profile> profile(@AuthenticationPrincipal AuthUser user) {
        return R.ok(authService.profile(user.userId()));
    }
}
