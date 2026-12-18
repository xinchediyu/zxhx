package com.skillroute.domain.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-05~10 用户管理 DTO（04 §4.11；响应安全字段不含 password_hash）。
 */
public final class AdminUserDto {

    private AdminUserDto() {
    }

    /**
     * 分页信封（04 §2.3：page 从 1 起，默认 10 最大 100）。
     *
     * @param <T> 列表元素类型
     */
    public record PageResult<T>(
            /** 当前页数据 */
            @Schema(description = "当前页数据")
            List<T> list,

            /** 满足筛选的总条数 */
            @Schema(description = "满足筛选的总条数")
            long total,

            /** 当前页码（从 1 起） */
            @Schema(description = "当前页码（从 1 起）")
            long page,

            /** 页大小（默认 10，上限 100） */
            @Schema(description = "页大小（默认 10，上限 100）")
            long pageSize) {
    }

    /**
     * 角色引用（role_code/role_name）。
     */
    public record RoleRef(
            /** 角色编码 */
            @Schema(description = "角色编码")
            String roleCode,

            /** 角色名称 */
            @Schema(description = "角色名称")
            String roleName) {
    }

    /**
     * 用户安全字段 + 角色引用（B-B12-05/06/07 响应；不含 password_hash）。
     */
    public record UserView(
            /** 用户 ID */
            @Schema(description = "用户 ID")
            Long id,

            /** 登录账号（全局唯一，含已删占用） */
            @Schema(description = "登录账号（全局唯一，含已删占用）")
            String username,

            /** 昵称/姓名（展示用） */
            @Schema(description = "昵称/姓名（展示用）")
            String nickname,

            /** 账号状态：active=正常 disabled=已禁用 */
            @Schema(description = "账号状态：active=正常 disabled=已禁用")
            String status,

            /** 首登改密标记：true=需先改密才能执行写操作 */
            @Schema(description = "首登改密标记：true=需先改密才能执行写操作")
            Boolean mustChangePassword,

            /** 最近登录时间（UTC） */
            @Schema(description = "最近登录时间（UTC）")
            LocalDateTime lastLoginAt,

            /** 逻辑删除标记：0=未删除 1=已删除（可恢复，B 类占用） */
            @Schema(description = "逻辑删除标记：0=未删除 1=已删除（可恢复，B 类占用）")
            Integer deleted,

            /** 创建时间（UTC） */
            @Schema(description = "创建时间（UTC）")
            LocalDateTime createTime,

            /** 绑定角色引用列表 */
            @Schema(description = "绑定角色引用列表")
            List<RoleRef> roles) {
    }

    /**
     * B-B12-06 用户新增：username 唯一、nickname 必填、role_ids 必填非空；
     * 初始密码默认 123456 + must_change_password=1（设计口径）。
     */
    public record CreateUserRequest(
            /** 登录账号（全局唯一，含已删行占用） */
            @Schema(description = "登录账号（全局唯一，含已删行占用）")
            @NotNull(message = "用户名不能为空")
            @Size(min = 1, max = 50, message = "用户名长度不能超过 50 位")
            String username,

            /** 昵称/姓名（展示用，必填） */
            @Schema(description = "昵称/姓名（展示用，必填）")
            @NotNull(message = "昵称不能为空")
            @Size(max = 50, message = "昵称长度不能超过 50 位")
            String nickname,

            /** 角色 ID 列表（至少一个，角色须存在且未删除） */
            @Schema(description = "角色 ID 列表（至少一个，角色须存在且未删除）")
            @NotEmpty(message = "至少指定一个角色")
            List<Long> roleIds) {
    }

    /**
     * B-B12-07 用户修改：nickname/status/role_ids 选填（role_ids 全量覆盖）；
     * 禁改 username/password_hash（04 §4.11）。
     */
    public record UpdateUserRequest(
            /** 昵称/姓名（选填，空则不更新） */
            @Schema(description = "昵称/姓名（选填，空则不更新）")
            @Size(max = 50, message = "昵称长度不能超过 50 位")
            String nickname,

            /** 账号状态（选填）：active/disabled；置 disabled 即撤销全部会话 */
            @Schema(description = "账号状态（选填）：active/disabled；置 disabled 即撤销全部会话")
            @Pattern(regexp = "active|disabled", message = "状态取值须为 active 或 disabled")
            String status,

            /** 角色 ID 列表（选填；传入即全量覆盖旧绑定） */
            @Schema(description = "角色 ID 列表（选填；传入即全量覆盖旧绑定）")
            List<Long> roleIds) {
    }
}
