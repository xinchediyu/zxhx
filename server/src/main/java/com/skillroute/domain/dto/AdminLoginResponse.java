package com.skillroute.domain.dto;

import com.skillroute.domain.entity.SysMenu;
import com.skillroute.domain.entity.SysRole;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B 端登录态载荷（B-B12-01 响应 data）与当前用户权限（B-B12-03 响应 data）。
 */
public record AdminLoginResponse(
        /** 后台端 JWT（Bearer，D3 双端独立） */
        @Schema(description = "后台端 JWT（Bearer，D3 双端独立）")
        String token,

        /** token 有效时长（秒），与 Redis 会话 TTL 同步 */
        @Schema(description = "token 有效时长（秒），与 Redis 会话 TTL 同步")
        long expiresIn,

        /** 首登改密标记（true=仅放行改密/登出，写操作 403 code=10005，BR-SYS-01） */
        @Schema(description = "首登改密标记（true=仅放行改密/登出，写操作 403 code=10005，BR-SYS-01）")
        Boolean mustChangePassword,

        /** 当前登录用户安全字段（不含 password_hash） */
        @Schema(description = "当前登录用户安全字段（不含 password_hash）")
        AdminUserBrief user) {

    /**
     * 后台用户安全字段；must_change_password 仅 B-B12-03 me 返回（登录载荷走顶层字段，04 §4.11）。
     */
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record AdminUserBrief(
            /** 用户 ID */
            @Schema(description = "用户 ID")
            Long id,

            /** 登录账号（全局唯一） */
            @Schema(description = "登录账号（全局唯一）")
            String username,

            /** 昵称/姓名（展示用） */
            @Schema(description = "昵称/姓名（展示用）")
            String nickname,

            /** 账号状态：active=正常 disabled=已禁用 */
            @Schema(description = "账号状态：active=正常 disabled=已禁用")
            String status,

            /** 首登改密标记（仅 me 响应携带，登录响应省略） */
            @Schema(description = "首登改密标记（仅 me 响应携带，登录响应省略）")
            Boolean mustChangePassword) {
    }

    /**
     * B-B12-03：当前用户与权限（前端菜单树渲染 + 按钮显隐依据，服务端仍全量校验）。
     */
    public record Me(
            /** 当前用户安全字段（含 must_change_password） */
            @Schema(description = "当前用户安全字段（含 must_change_password）")
            AdminUserBrief user,

            /** 角色列表（role_code/role_name/data_scope） */
            @Schema(description = "角色列表（role_code/role_name/data_scope）")
            List<RoleItem> roles,

            /** 菜单树（directory/menu/button 层级结构） */
            @Schema(description = "菜单树（directory/menu/button 层级结构）")
            List<MenuNode> menus,

            /** 按钮级权限码全集（permission_code 去重排序） */
            @Schema(description = "按钮级权限码全集（permission_code 去重排序）")
            List<String> permissionCodes) {
    }

    /**
     * 角色摘要（role_code/role_name/data_scope，04 B-B12-03）。
     */
    public record RoleItem(
            /** 角色编码（如 super_admin） */
            @Schema(description = "角色编码（如 super_admin）")
            String roleCode,

            /** 角色名称（如 超级管理员） */
            @Schema(description = "角色名称（如 超级管理员）")
            String roleName,

            /** 数据范围：all=全部 own=仅本人相关（BR-SYS-04） */
            @Schema(description = "数据范围：all=全部 own=仅本人相关（BR-SYS-04）")
            String dataScope) {

        /** 由角色实体装配角色摘要 */
        public static RoleItem of(SysRole r) {
            return new RoleItem(r.getRoleCode(), r.getRoleName(), r.getDataScope());
        }
    }

    /**
     * 菜单树节点（directory/menu/button，04 B-B12-03）。
     */
    public record MenuNode(
            /** 菜单 ID */
            @Schema(description = "菜单 ID")
            Long id,

            /** 父级菜单 ID（0=根节点） */
            @Schema(description = "父级菜单 ID（0=根节点）")
            Long parentId,

            /** 菜单名称 */
            @Schema(description = "菜单名称")
            String menuName,

            /** 节点类型：directory=目录 menu=菜单 button=按钮 */
            @Schema(description = "节点类型：directory=目录 menu=菜单 button=按钮")
            String menuType,

            /** 按钮权限码（如 question:audit；目录/菜单可空） */
            @Schema(description = "按钮权限码（如 question:audit；目录/菜单可空）")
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

            /** 子节点（递归树形；叶子为空列表） */
            @Schema(description = "子节点（递归树形；叶子为空列表）")
            List<MenuNode> children) {

        /** 由菜单实体装配树节点（children 由调用方递归传入） */
        public static MenuNode of(SysMenu m, List<MenuNode> children) {
            return new MenuNode(m.getId(), m.getParentId(), m.getMenuName(), m.getMenuType(),
                    m.getPermissionCode(), m.getPath(), m.getIcon(), m.getSortOrder(),
                    m.getVisible(), children);
        }
    }
}
