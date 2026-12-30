package com.skillroute.domain.vo;

import com.skillroute.enums.EnableStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 角色全字段 + 计算字段 menu_count/user_count（04：计算字段不落表）；
 * menu_ids 为 B-B12-15 全量覆盖的回显依据（2026-12-18 主人拍板增补，04 §4.11 已同步）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminRoleVo {

    /** 角色 ID */
    @Schema(description = "角色 ID")
    private Long id;

    /** 角色编码（全局唯一，创建后不可改） */
    @Schema(description = "角色编码（全局唯一，创建后不可改）")
    private String roleCode;

    /** 角色名称 */
    @Schema(description = "角色名称")
    private String roleName;

    /** 数据范围：all=全部 own=仅本人相关（BR-SYS-04） */
    @Schema(description = "数据范围：all=全部 own=仅本人相关（BR-SYS-04）")
    private String dataScope;

    /** 角色职责描述（选填） */
    @Schema(description = "角色职责描述（选填）")
    private String description;

    /** 角色状态：1=正常 2=停用 */
    @Schema(description = "角色状态：1=正常 2=停用")
    private EnableStatus status;

    /** 逻辑删除标记：0=未删除 1=已删除（B 类占用） */
    @Schema(description = "逻辑删除标记：0=未删除 1=已删除（B 类占用）")
    private Integer deleted;

    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;

    /** 计算字段：绑定菜单数（不落表） */
    @Schema(description = "计算字段：绑定菜单数（不落表）")
    private long menuCount;

    /** 计算字段：绑定用户数（不落表） */
    @Schema(description = "计算字段：绑定用户数（不落表）")
    private long userCount;

    /** 当前分配的菜单 ID 列表（B-B12-15 全量覆盖回显依据） */
    @Schema(description = "当前分配的菜单 ID 列表（B-B12-15 全量覆盖回显依据）")
    private List<Long> menuIds;
}
