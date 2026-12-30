package com.skillroute.domain.vo;

import com.skillroute.enums.EnableStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 菜单全字段 + 树形 children（B-B12-16 树 /17、18 单节点响应）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminMenuVo {

    /** 菜单 ID */
    @Schema(description = "菜单 ID")
    private Long id;

    /** 父级菜单 ID（0=根节点） */
    @Schema(description = "父级菜单 ID（0=根节点）")
    private Long parentId;

    /** 菜单/按钮名称 */
    @Schema(description = "菜单/按钮名称")
    private String menuName;

    /** 节点类型：directory=目录 menu=菜单 button=按钮 */
    @Schema(description = "节点类型：directory=目录 menu=菜单 button=按钮")
    private String menuType;

    /** 按钮权限码（全局唯一含已删占用；目录/菜单可空） */
    @Schema(description = "按钮权限码（全局唯一含已删占用；目录/菜单可空）")
    private String permissionCode;

    /** 前端路由路径（如 /admin/content；按钮可空） */
    @Schema(description = "前端路由路径（如 /admin/content；按钮可空）")
    private String path;

    /** 图标标识 */
    @Schema(description = "图标标识")
    private String icon;

    /** 排序号（同级升序） */
    @Schema(description = "排序号（同级升序）")
    private Integer sortOrder;

    /** 是否可见：true=显示 false=隐藏 */
    @Schema(description = "是否可见：true=显示 false=隐藏")
    private Boolean visible;

    /** 状态：1=正常 2=停用 */
    @Schema(description = "状态：1=正常 2=停用")
    private EnableStatus status;

    /** 逻辑删除标记：0=未删除 1=已删除 */
    @Schema(description = "逻辑删除标记：0=未删除 1=已删除")
    private Integer deleted;

    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;

    /** 子节点（递归树形；叶子为空列表） */
    @Schema(description = "子节点（递归树形；叶子为空列表）")
    private List<AdminMenuVo> children;
}
