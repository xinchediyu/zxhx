package com.skillroute.domain.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-07 用户修改：nickname/status/role_ids 选填（role_ids 全量覆盖）；
 * 禁改 username/password_hash（04 §4.11）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserDto {

    /** 昵称/姓名（选填，空则不更新） */
    @Schema(description = "昵称/姓名（选填，空则不更新）")
    @Size(max = 50, message = "昵称长度不能超过 50 位")
    private String nickname;

    /** 账号状态（选填）：active/disabled；置 disabled 即撤销全部会话 */
    @Schema(description = "账号状态（选填）：active/disabled；置 disabled 即撤销全部会话")
    @Pattern(regexp = "active|disabled", message = "状态取值须为 active 或 disabled")
    private String status;

    /** 角色 ID 列表（选填；传入即全量覆盖旧绑定） */
    @Schema(description = "角色 ID 列表（选填；传入即全量覆盖旧绑定）")
    private List<Long> roleIds;
}
