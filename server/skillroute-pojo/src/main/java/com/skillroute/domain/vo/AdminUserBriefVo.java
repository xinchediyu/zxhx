package com.skillroute.domain.vo;

import com.skillroute.enums.EnableStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 后台用户安全字段；must_change_password 仅 B-B12-03 me 返回（登录载荷走顶层字段，04 §4.11）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdminUserBriefVo {

    /** 用户 ID */
    @Schema(description = "用户 ID")
    private Long id;

    /** 登录账号（全局唯一） */
    @Schema(description = "登录账号（全局唯一）")
    private String username;

    /** 昵称/姓名（展示用） */
    @Schema(description = "昵称/姓名（展示用）")
    private String nickname;

    /** 账号状态：1=正常 2=已禁用 */
    @Schema(description = "账号状态：1=正常 2=已禁用")
    private EnableStatus status;

    /** 首登改密标记（仅 me 响应携带，登录响应省略） */
    @Schema(description = "首登改密标记（仅 me 响应携带，登录响应省略）")
    private Boolean mustChangePassword;
}
