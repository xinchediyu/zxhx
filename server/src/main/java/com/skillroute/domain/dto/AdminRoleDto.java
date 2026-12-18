package com.skillroute.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-11~15 角色管理 DTO（04 §4.11）。
 */
public final class AdminRoleDto {

    private AdminRoleDto() {
    }

    /**
     * 角色全字段 + 计算字段 menu_count/user_count（04：计算字段不落表）；
     * menu_ids 为 B-B12-15 全量覆盖的回显依据（2026-12-18 主人拍板增补，04 §4.11 已同步）。
     */
    public record RoleView(
            /** 角色 ID */
            @Schema(description = "角色 ID")
            Long id,

            /** 角色编码（全局唯一，创建后不可改） */
            @Schema(description = "角色编码（全局唯一，创建后不可改）")
            String roleCode,

            /** 角色名称 */
            @Schema(description = "角色名称")
            String roleName,

            /** 数据范围：all=全部 own=仅本人相关（BR-SYS-04） */
            @Schema(description = "数据范围：all=全部 own=仅本人相关（BR-SYS-04）")
            String dataScope,

            /** 角色职责描述（选填） */
            @Schema(description = "角色职责描述（选填）")
            String description,

            /** 角色状态：active=正常 disabled=停用 */
            @Schema(description = "角色状态：active=正常 disabled=停用")
            String status,

            /** 逻辑删除标记：0=未删除 1=已删除（B 类占用） */
            @Schema(description = "逻辑删除标记：0=未删除 1=已删除（B 类占用）")
            Integer deleted,

            /** 创建时间（UTC） */
            @Schema(description = "创建时间（UTC）")
            LocalDateTime createTime,

            /** 更新时间（UTC） */
            @Schema(description = "更新时间（UTC）")
            LocalDateTime updateTime,

            /** 计算字段：绑定菜单数（不落表） */
            @Schema(description = "计算字段：绑定菜单数（不落表）")
            long menuCount,

            /** 计算字段：绑定用户数（不落表） */
            @Schema(description = "计算字段：绑定用户数（不落表）")
            long userCount,

            /** 当前分配的菜单 ID 列表（B-B12-15 全量覆盖回显依据） */
            @Schema(description = "当前分配的菜单 ID 列表（B-B12-15 全量覆盖回显依据）")
            List<Long> menuIds) {
    }

    /**
     * B-B12-12 角色新增：role_code 全局唯一（含已删占用）。
     */
    public record CreateRoleRequest(
            /** 角色编码（如 custom_editor，全局唯一） */
            @Schema(description = "角色编码（如 custom_editor，全局唯一）")
            @NotBlank(message = "角色编码不能为空")
            @Size(max = 50, message = "角色编码长度不能超过 50 位")
            String roleCode,

            /** 角色名称（如 内容编辑） */
            @Schema(description = "角色名称（如 内容编辑）")
            @NotBlank(message = "角色名称不能为空")
            @Size(max = 50, message = "角色名称长度不能超过 50 位")
            String roleName,

            /** 数据范围（必填）：all=全部 own=仅本人相关 */
            @Schema(description = "数据范围（必填）：all=全部 own=仅本人相关")
            @NotNull(message = "数据范围不能为空")
            @Pattern(regexp = "all|own", message = "数据范围取值须为 all 或 own")
            String dataScope,

            /** 角色职责描述（选填） */
            @Schema(description = "角色职责描述（选填）")
            @Size(max = 200, message = "描述长度不能超过 200 位")
            String description) {
    }

    /**
     * B-B12-13 角色修改：role_code 不可改（04 §4.11）。
     */
    public record UpdateRoleRequest(
            /** 角色名称（选填，空则不更新） */
            @Schema(description = "角色名称（选填，空则不更新）")
            @Size(max = 50, message = "角色名称长度不能超过 50 位")
            String roleName,

            /** 数据范围（选填）：all/own */
            @Schema(description = "数据范围（选填）：all/own")
            @Pattern(regexp = "all|own", message = "数据范围取值须为 all 或 own")
            String dataScope,

            /** 角色职责描述（选填，传 null 清空） */
            @Schema(description = "角色职责描述（选填，传 null 清空）")
            @Size(max = 200, message = "描述长度不能超过 200 位")
            String description,

            /** 角色状态（选填）：active/disabled */
            @Schema(description = "角色状态（选填）：active/disabled")
            @Pattern(regexp = "active|disabled", message = "状态取值须为 active 或 disabled")
            String status) {
    }

    /**
     * B-B12-15 菜单分配请求（menu_ids 全量覆盖 sys_role_menu）。
     */
    public record AssignMenusRequest(
            /** 菜单 ID 列表（全量覆盖；须为存在且未删除的菜单，可为空数组表示清空） */
            @Schema(description = "菜单 ID 列表（全量覆盖；须为存在且未删除的菜单，可为空数组表示清空）")
            @NotNull(message = "菜单 ID 列表不能为空")
            List<Long> menuIds) {
    }

    /**
     * B-B12-15 菜单分配响应。
     */
    public record AssignMenusResponse(
            /** 被分配的角色 ID */
            @Schema(description = "被分配的角色 ID")
            Long roleId,

            /** 分配后的菜单数量 */
            @Schema(description = "分配后的菜单数量")
            long menuCount) {
    }
}
