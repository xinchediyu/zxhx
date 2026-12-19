package com.skillroute.domain.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-06 用户新增：username 唯一、nickname 必填、role_ids 必填非空；
 * 初始密码默认 123456 + must_change_password=1（设计口径）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserDto {

    /** 登录账号（全局唯一，含已删行占用） */
    @Schema(description = "登录账号（全局唯一，含已删行占用）")
    @NotNull(message = "用户名不能为空")
    @Size(min = 1, max = 50, message = "用户名长度不能超过 50 位")
    private String username;

    /** 昵称/姓名（展示用，必填） */
    @Schema(description = "昵称/姓名（展示用，必填）")
    @NotNull(message = "昵称不能为空")
    @Size(max = 50, message = "昵称长度不能超过 50 位")
    private String nickname;

    /** 角色 ID 列表（至少一个，角色须存在且未删除） */
    @Schema(description = "角色 ID 列表（至少一个，角色须存在且未删除）")
    @NotEmpty(message = "至少指定一个角色")
    private List<Long> roleIds;
}
