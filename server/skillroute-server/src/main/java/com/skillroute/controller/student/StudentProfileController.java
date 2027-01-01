package com.skillroute.controller.student;

import com.skillroute.result.R;
import com.skillroute.context.AuthUser;
import com.skillroute.service.StudentAuthService;
import com.skillroute.domain.dto.ChangePasswordDto;
import com.skillroute.domain.dto.UpdateProfileDto;
import com.skillroute.domain.vo.StudentLoginVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import com.skillroute.domain.dto.ChangePasswordDto;
import com.skillroute.domain.vo.StudentLoginVo;
import com.skillroute.domain.vo.StudentProfileVo;

/**
 * C 端个人中心（A1）：C-A1-04 当前用户信息 / C-A1-05 修改个人信息 /
 * C-A1-06 上传头像 / C-A1-07 修改密码。
 */
@RestController
@RequestMapping("/api/student")
@Slf4j
@Tag(name = "C端个人中心")
@RequiredArgsConstructor
public class StudentProfileController {

    private final StudentAuthService authService;

    /**
     * C-A1-04 当前用户信息（学员）
     *
     * @param user 当前登录学员
     * @return 统一响应（个人资料 + 统计卡计算字段）
     */
    @GetMapping("/profile")
    @Operation(summary = "查询当前用户信息")
    public R<StudentProfileVo> profile(@AuthenticationPrincipal AuthUser user) {
        log.info("C-A1-04 当前用户信息 userId={}", user.userId());
        return R.ok(authService.profile(user.userId()));
    }

    /**
     * C-A1-05 修改个人信息（仅 username/email/gender，白名单外字段不可经本接口修改）
     *
     * @param user 当前登录学员
     * @param request 修改请求体（三字段均选填，缺省不修改）
     * @return 统一响应（更新后的完整个人资料，同 C-A1-04 结构）
     */
    @PutMapping("/profile")
    @Operation(summary = "修改个人信息")
    public R<StudentProfileVo> updateProfile(@AuthenticationPrincipal AuthUser user,
                                             @Valid @RequestBody UpdateProfileDto request) {
        log.info("C-A1-05 修改个人信息 userId={}", user.userId());
        return R.ok(authService.updateProfile(user.userId(), request));
    }

    /**
     * C-A1-06 上传头像（multipart file，JPG/PNG ≤2MB，入 OSS）
     *
     * @param user 当前登录学员
     * @param file 头像文件
     * @return 统一响应（{avatar_url}）
     */
    @PostMapping("/profile/avatar")
    @Operation(summary = "上传头像")
    public R<Map<String, String>> uploadAvatar(@AuthenticationPrincipal AuthUser user,
                                               @RequestParam(value = "file", required = false) MultipartFile file) {
        // required=false：缺参不抛 MissingServletRequestPart（会变 500），交服务层空检查返回 20002
        log.info("C-A1-06 上传头像 userId={} size={}", user.userId(), file == null ? 0 : file.getSize());
        String avatarUrl = authService.uploadAvatar(user.userId(), file);
        return R.ok(Map.of("avatar_url", avatarUrl));
    }

    /**
     * C-A1-07 修改密码（会话保持有效，Q-C 拍板）
     *
     * @param user 当前登录学员
     * @param request 改密请求体（old_password、new_password 6~20 位）
     * @return 统一响应（改密成功 data 为空对象，会话保持有效）
     */
    @PutMapping("/profile/password")
    @Operation(summary = "修改密码")
    public R<Map<String, Object>> changePassword(@AuthenticationPrincipal AuthUser user,
                                                 @Valid @RequestBody ChangePasswordDto request) {
        log.info("C-A1-07 修改密码 userId={}", user.userId());
        authService.changePassword(user.userId(), request.getOldPassword(), request.getNewPassword());
        return R.ok(Map.of());
    }
}
