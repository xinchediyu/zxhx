package com.skillroute.controller.admin;

import com.skillroute.utils.ClientIp;
import com.skillroute.result.R;
import com.skillroute.context.AuthUser;
import com.skillroute.service.AdminAuthService;
import com.skillroute.domain.vo.AdminLoginVo;
import com.skillroute.domain.dto.ChangePasswordDto;
import com.skillroute.domain.dto.LoginDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import com.skillroute.domain.dto.ChangePasswordDto;
import com.skillroute.domain.dto.LoginDto;
import com.skillroute.domain.vo.AdminLoginVo;
import com.skillroute.domain.vo.AdminMeVo;

/**
 * B 端系统认证（B12）：B-B12-01 登录 / B-B12-02 登出 / B-B12-03 当前用户与权限 / B-B12-04 修改本人密码。
 */
@RestController
@RequestMapping("/api/admin/auth")
@Slf4j
@Tag(name = "B端系统认证")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService authService;


    /**
     * B-B12-01 后台登录（匿名，IP+账号频控 + 连错锁定）
     *
     * @param request 登录请求体（username 必填、password 必填，04 B-B12-01）
     * @param httpRequest 原生 HTTP 请求（经 X-Forwarded-For 解析客户端 IP 供 IP+账号频控）
     * @return 登录态载荷（token、expires_in、must_change_password、user）
     */
    @PostMapping("/login")
    @Operation(summary = "后台登录")
    public R<AdminLoginVo> login(@Valid @RequestBody LoginDto request,
                                       HttpServletRequest httpRequest) {
        String ip = ClientIp.resolve(httpRequest);
        log.info("B-B12-01 后台登录 username={} ip={}", request.getUsername(), ip);
        return R.ok(authService.login(request, ip));
    }

    /**
     * B-B12-02 后台登出
     *
     * @param user 当前登录用户（AdminJwtAuthFilter 解析 JWT 注入）
     * @return 统一响应（登出成功，data 为空对象）
     */
    @PostMapping("/logout")
    @Operation(summary = "后台退出")
    public R<Map<String, Object>> logout(@AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-02 后台登出 userId={}", user.userId());
        authService.logout(user);
        return R.ok(Map.of());
    }

    /**
     * B-B12-03 当前用户与权限（菜单树 + 按钮权限码，前端渲染依据）
     *
     * @param user 当前登录用户
     * @return 统一响应（当前用户角色、菜单树与按钮权限码）
     */
    @GetMapping("/me")
    @Operation(summary = "当前用户与权限")
    public R<AdminMeVo> me(@AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-03 当前用户权限 userId={}", user.userId());
        return R.ok(authService.me(user));
    }

    /**
     * B-B12-04 修改本人密码（首登改密门禁白名单接口，会话保持有效）
     *
     * @param user 当前登录用户（首登改密门禁白名单接口）
     * @param request 改密请求体（old_password、new_password 6~20 位）
     * @return 统一响应（改密成功 data 为空对象，会话保持有效）
     */
    @PutMapping("/password")
    @Operation(summary = "修改本人密码")
    public R<Map<String, Object>> changePassword(@AuthenticationPrincipal AuthUser user,
                                                 @Valid @RequestBody ChangePasswordDto request) {
        log.info("B-B12-04 修改本人密码 userId={}", user.userId());
        authService.changePassword(user, request.getOldPassword(), request.getNewPassword());
        return R.ok(Map.of());
    }
}
