package com.skillroute.domain.vo;

import com.skillroute.domain.entity.SysMenu;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 菜单树节点（directory/menu/button，04 B-B12-03）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminMenuNodeVo {

    /** 菜单 ID */
    @Schema(description = "菜单 ID")
    private Long id;

    /** 父级菜单 ID（0=根节点） */
    @Schema(description = "父级菜单 ID（0=根节点）")
    private Long parentId;

    /** 菜单名称 */
    @Schema(description = "菜单名称")
    private String menuName;

    /** 节点类型：directory=目录 menu=菜单 button=按钮 */
    @Schema(description = "节点类型：directory=目录 menu=菜单 button=按钮")
    private String menuType;

    /** 按钮权限码（如 question:audit；目录/菜单可空） */
    @Schema(description = "按钮权限码（如 question:audit；目录/菜单可空）")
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

    /** 子节点（递归树形；叶子为空列表） */
    @Schema(description = "子节点（递归树形；叶子为空列表）")
    private List<AdminMenuNodeVo> children;

    /**
     * 由菜单实体装配树节点（children 由调用方递归传入）。
     *
     * @param m        菜单实体
     * @param children 子节点列表
     * @return 树节点
     */
    public static AdminMenuNodeVo of(SysMenu m, List<AdminMenuNodeVo> children) {
        return new AdminMenuNodeVo(m.getId(), m.getParentId(), m.getMenuName(), m.getMenuType(),
                m.getPermissionCode(), m.getPath(), m.getIcon(), m.getSortOrder(),
                m.getVisible(), children);
    }
}
