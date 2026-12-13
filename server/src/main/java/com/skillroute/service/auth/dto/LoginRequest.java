package com.skillroute.service.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求（C-A1-02 / B-B12-01 共用）：username 必填、password 必填。
 */
public record LoginRequest(
        @NotBlank(message = "用户名不能为空") String username,
        @NotBlank(message = "密码不能为空") String password) {
}
