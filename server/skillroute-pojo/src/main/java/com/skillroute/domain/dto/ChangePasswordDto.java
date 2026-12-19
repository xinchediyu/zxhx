package com.skillroute.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 修改密码请求（C-A1-07 / B-B12-04 共用）：原密码 + 新密码 6~20 位。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordDto {

    /** 原密码（校验失败 400 code=10007，fieldErrors 指向 old_password） */
    @Schema(description = "原密码（校验失败 400 code=10007，fieldErrors 指向 old_password）")
    @NotBlank(message = "原密码不能为空")
    private String oldPassword;

    /** 新密码（6~20 位，BCrypt 加盐存储；修改成功当前会话保持有效，Q-C 拍板） */
    @Schema(description = "新密码（6~20 位，BCrypt 加盐存储；修改成功当前会话保持有效，Q-C 拍板）")
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度须为 6-20 位")
    private String newPassword;
}
