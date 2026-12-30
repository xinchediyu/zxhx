package com.skillroute.domain.vo;

import com.skillroute.enums.EnableStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户安全字段 + 角色引用（B-B12-05/06/07 响应；不含 password_hash）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserVo {

    /** 用户 ID */
    @Schema(description = "用户 ID")
    private Long id;

    /** 登录账号（全局唯一，含已删占用） */
    @Schema(description = "登录账号（全局唯一，含已删占用）")
    private String username;

    /** 昵称/姓名（展示用） */
    @Schema(description = "昵称/姓名（展示用）")
    private String nickname;

    /** 账号状态：1=正常 2=已禁用 */
    @Schema(description = "账号状态：1=正常 2=已禁用")
    private EnableStatus status;

    /** 首登改密标记：true=需先改密才能执行写操作 */
    @Schema(description = "首登改密标记：true=需先改密才能执行写操作")
    private Boolean mustChangePassword;

    /** 最近登录时间（UTC） */
    @Schema(description = "最近登录时间（UTC）")
    private LocalDateTime lastLoginAt;

    /** 逻辑删除标记：0=未删除 1=已删除（可恢复，B 类占用） */
    @Schema(description = "逻辑删除标记：0=未删除 1=已删除（可恢复，B 类占用）")
    private Integer deleted;

    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;

    /** 绑定角色引用列表 */
    @Schema(description = "绑定角色引用列表")
    private List<RoleRefVo> roles;
}
