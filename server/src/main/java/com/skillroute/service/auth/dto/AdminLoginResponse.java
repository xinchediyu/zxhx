package com.skillroute.service.auth.dto;

import com.skillroute.infrastructure.entity.SysMenu;
import com.skillroute.infrastructure.entity.SysRole;

import java.util.List;

/**
 * B 端登录态载荷（B-B12-01 响应 data）与当前用户权限（B-B12-03 响应 data）。
 */
public record AdminLoginResponse(
        String token,
        long expiresIn,
        Boolean mustChangePassword,
        AdminUserBrief user) {

    /** 后台用户安全字段 */
    public record AdminUserBrief(Long id, String username, String nickname, String status) {
    }

    /** B-B12-03：当前用户与权限 */
    public record Me(
            AdminUserBrief user,
            List<RoleItem> roles,
            List<MenuNode> menus,
            List<String> permissionCodes) {
    }

    /** 角色摘要（role_code/role_name/data_scope，04 B-B12-03） */
    public record RoleItem(String roleCode, String roleName, String dataScope) {

        public static RoleItem of(SysRole r) {
            return new RoleItem(r.getRoleCode(), r.getRoleName(), r.getDataScope());
        }
    }

    /** 菜单树节点（directory/menu/button，04 B-B12-03） */
    public record MenuNode(
            Long id,
            Long parentId,
            String menuName,
            String menuType,
            String permissionCode,
            String path,
            String icon,
            Integer sortOrder,
            Boolean visible,
            List<MenuNode> children) {

        public static MenuNode of(SysMenu m, List<MenuNode> children) {
            return new MenuNode(m.getId(), m.getParentId(), m.getMenuName(), m.getMenuType(),
                    m.getPermissionCode(), m.getPath(), m.getIcon(), m.getSortOrder(),
                    m.getVisible(), children);
        }
    }
}
