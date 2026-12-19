package com.skillroute.domain.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * C-A1-01 注册请求：username 5~50 全局唯一、password 6~20、email 选填唯一、agreed 须为 true。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegisterDto {

    /** 登录账号（5~50 位，全局唯一；与展示名为同一字段，FR-AUTH-01 拍板） */
    @Schema(description = "登录账号（5~50 位，全局唯一；与展示名为同一字段，FR-AUTH-01 拍板）")
    @NotBlank(message = "用户名不能为空")
    @Size(min = 5, max = 50, message = "用户名长度须为 5-50 位")
    private String username;

    /** 登录密码（6~20 位，注册成功后 BCrypt 加盐存储并自动登录） */
    @Schema(description = "登录密码（6~20 位，注册成功后 BCrypt 加盐存储并自动登录）")
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度须为 6-20 位")
    private String password;

    /** 邮箱（选填，全局唯一；用于找回密码，C-A1-08/09 依赖） */
    @Schema(description = "邮箱（选填，全局唯一；用于找回密码，C-A1-08/09 依赖）")
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过 100 位")
    private String email;

    /** 用户协议勾选标记（必须为 true，否则 400 code=20001 指向 agreed） */
    @Schema(description = "用户协议勾选标记（必须为 true，否则 400 code=20001 指向 agreed）")
    private Boolean agreed;
}
