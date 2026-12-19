package com.skillroute.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 登录请求（C-A1-02 / B-B12-01 共用）：username 必填、password 必填。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginDto {

    /** 登录账号（学员名或后台用户名） */
    @Schema(description = "登录账号（学员名或后台用户名）")
    @NotBlank(message = "用户名不能为空")
    private String username;

    /** 登录密码（明文传输，服务端 BCrypt 比对，不落日志不回显） */
    @Schema(description = "登录密码（明文传输，服务端 BCrypt 比对，不落日志不回显）")
    @NotBlank(message = "密码不能为空")
    private String password;
}
