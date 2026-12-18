package com.skillroute.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-16~19 菜单管理 DTO（04 §4.11：树形不分页，逐行维护无批量 T-40）。
 */
public final class AdminMenuDto {

    private AdminMenuDto() {
    }

    /**
     * 菜单全字段 + 树形 children（B-B12-16 树 /17、18 单节点响应）。
     */
    public record MenuView(
            /** 菜单 ID */
            @Schema(description = "菜单 ID")
            Long id,

            /** 父级菜单 ID（0=根节点） */
            @Schema(description = "父级菜单 ID（0=根节点）")
            Long parentId,

            /** 菜单/按钮名称 */
            @Schema(description = "菜单/按钮名称")
            String menuName,

            /** 节点类型：directory=目录 menu=菜单 button=按钮 */
            @Schema(description = "节点类型：directory=目录 menu=菜单 button=按钮")
            String menuType,

            /** 按钮权限码（全局唯一含已删占用；目录/菜单可空） */
            @Schema(description = "按钮权限码（全局唯一含已删占用；目录/菜单可空）")
            String permissionCode,

            /** 前端路由路径（如 /admin/content；按钮可空） */
            @Schema(description = "前端路由路径（如 /admin/content；按钮可空）")
            String path,

            /** 图标标识 */
            @Schema(description = "图标标识")
            String icon,

            /** 排序号（同级升序） */
            @Schema(description = "排序号（同级升序）")
            Integer sortOrder,

            /** 是否可见：true=显示 false=隐藏 */
            @Schema(description = "是否可见：true=显示 false=隐藏")
            Boolean visible,

            /** 状态：active=正常 disabled=停用 */
            @Schema(description = "状态：active=正常 disabled=停用")
            String status,

            /** 逻辑删除标记：0=未删除 1=已删除 */
            @Schema(description = "逻辑删除标记：0=未删除 1=已删除")
            Integer deleted,

            /** 创建时间（UTC） */
            @Schema(description = "创建时间（UTC）")
            LocalDateTime createTime,

            /** 更新时间（UTC） */
            @Schema(description = "更新时间（UTC）")
            LocalDateTime updateTime,

            /** 子节点（递归树形；叶子为空列表） */
            @Schema(description = "子节点（递归树形；叶子为空列表）")
            List<MenuView> children) {
    }

    /**
     * B-B12-17 菜单新增（parent_id 根=0；button 建议带 permission_code）。
     */
    public record CreateMenuRequest(
            /** 父级菜单 ID（必填；0=顶层根节点，非 0 须存在且未删除） */
            @Schema(description = "父级菜单 ID（必填；0=顶层根节点，非 0 须存在且未删除）")
            @NotNull(message = "父级 ID 不能为空")
            Long parentId,

            /** 菜单/按钮名称（必填，≤50 位） */
            @Schema(description = "菜单/按钮名称（必填，≤50 位）")
            @NotBlank(message = "菜单名称不能为空")
            @Size(max = 50, message = "菜单名称长度不能超过 50 位")
            String menuName,

            /** 节点类型（必填）：directory/menu/button */
            @Schema(description = "节点类型（必填）：directory/menu/button")
            @NotBlank(message = "菜单类型不能为空")
            @Pattern(regexp = "directory|menu|button", message = "菜单类型取值须为 directory/menu/button")
            String menuType,

            /** 按钮权限码（选填，全局唯一；button 节点建议必填） */
            @Schema(description = "按钮权限码（选填，全局唯一；button 节点建议必填）")
            @Size(max = 100, message = "权限码长度不能超过 100 位")
            String permissionCode,

            /** 前端路由路径（选填；按钮通常为空） */
            @Schema(description = "前端路由路径（选填；按钮通常为空）")
            @Size(max = 200, message = "路由长度不能超过 200 位")
            String path,

            /** 图标标识（选填） */
            @Schema(description = "图标标识（选填）")
            @Size(max = 50, message = "图标长度不能超过 50 位")
            String icon,

            /** 排序号（选填，默认 0，同级升序） */
            @Schema(description = "排序号（选填，默认 0，同级升序）")
            Integer sortOrder,

            /** 是否可见（选填，默认 true） */
            @Schema(description = "是否可见（选填，默认 true）")
            Boolean visible,

            /** 状态（选填，默认 active）：active/disabled */
            @Schema(description = "状态（选填，默认 active）：active/disabled")
            @Pattern(regexp = "active|disabled", message = "状态取值须为 active 或 disabled")
            String status) {
    }

    /**
     * B-B12-18 菜单修改（同新增可选字段；防父级指向自身或子孙）。
     */
    public record UpdateMenuRequest(
            /** 父级菜单 ID（选填；改父级时防环校验） */
            @Schema(description = "父级菜单 ID（选填；改父级时防环校验）")
            Long parentId,

            /** 菜单/按钮名称（选填） */
            @Schema(description = "菜单/按钮名称（选填）")
            String menuName,

            /** 节点类型（选填）：directory/menu/button */
            @Schema(description = "节点类型（选填）：directory/menu/button")
            String menuType,

            /** 按钮权限码（选填，全局唯一校验时排除自身） */
            @Schema(description = "按钮权限码（选填，全局唯一校验时排除自身）")
            String permissionCode,

            /** 前端路由路径（选填） */
            @Schema(description = "前端路由路径（选填）")
            String path,

            /** 图标标识（选填） */
            @Schema(description = "图标标识（选填）")
            String icon,

            /** 排序号（选填） */
            @Schema(description = "排序号（选填）")
            Integer sortOrder,

            /** 是否可见（选填） */
            @Schema(description = "是否可见（选填）")
            Boolean visible,

            /** 状态（选填）：active/disabled */
            @Schema(description = "状态（选填）：active/disabled")
            String status) {
    }
}
