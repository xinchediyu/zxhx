package com.skillroute.controller.student;

import com.skillroute.utils.ClientIp;
import com.skillroute.result.R;
import com.skillroute.context.AuthUser;
import com.skillroute.service.StudentAuthService;
import com.skillroute.domain.dto.LoginDto;
import com.skillroute.domain.dto.RegisterDto;
import com.skillroute.domain.vo.StudentLoginVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import com.skillroute.domain.dto.LoginDto;
import com.skillroute.domain.dto.RegisterDto;
import com.skillroute.domain.vo.StudentLoginVo;

/**
 * C 端账号认证（A1）：C-A1-01 注册 / C-A1-02 登录 / C-A1-03 登出。
 * 找回密码（C-A1-08/09）为 P1，随批 6 补齐。
 */
@RestController
@RequestMapping("/api/student/auth")
@Slf4j
@Tag(name = "C端账号认证")
@RequiredArgsConstructor
public class StudentAuthController {

    private final StudentAuthService authService;

    /**
     * C-A1-01 注册（匿名，IP+账号频控；201 注册即登录，04 §2.1 创建成功口径）
     *
     * @param request 注册请求体（username/password/email/agreed，04 C-A1-01）
     * @param httpRequest 原生 HTTP 请求（解析客户端 IP 供频控）
     * @return 统一响应（注册即登录载荷，HTTP 201）
     */
    @PostMapping("/register")
    @Operation(summary = "学员注册")
    public ResponseEntity<R<StudentLoginVo>> register(@Valid @RequestBody RegisterDto request,
                                                            HttpServletRequest httpRequest) {
        String ip = ClientIp.resolve(httpRequest);
        log.info("C-A1-01 注册 username={} ip={}", request.getUsername(), ip);
        StudentLoginVo data = authService.register(request, ip);
        return ResponseEntity.status(HttpStatus.CREATED).body(R.ok(data));
    }

    /**
     * C-A1-02 登录（匿名，IP+账号频控 + 连错锁定）
     *
     * @param request 登录请求体（username/password）
     * @param httpRequest 原生 HTTP 请求（解析客户端 IP 供频控）
     * @return 统一响应（登录态载荷）
     */
    @PostMapping("/login")
    @Operation(summary = "学员登录")
    public R<StudentLoginVo> login(@Valid @RequestBody LoginDto request,
                                         HttpServletRequest httpRequest) {
        String ip = ClientIp.resolve(httpRequest);
        log.info("C-A1-02 学员登录 username={} ip={}", request.getUsername(), ip);
        return R.ok(authService.login(request, ip));
    }

    /**
     * C-A1-03 登出（学员；重复登出幂等成功）
     *
     * @param user 当前登录学员
     * @return 统一响应（登出成功，data 为空对象）
     */
    @PostMapping("/logout")
    @Operation(summary = "学员退出")
    public R<Map<String, Object>> logout(@AuthenticationPrincipal AuthUser user) {
        log.info("C-A1-03 学员登出 userId={}", user.userId());
        authService.logout(user);
        return R.ok(Map.of());
    }
}
