package com.skillroute.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-03：当前用户与权限（前端菜单树渲染 + 按钮显隐依据，服务端仍全量校验）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminMeVo {

    /** 当前用户安全字段（含 must_change_password） */
    @Schema(description = "当前用户安全字段（含 must_change_password）")
    private AdminUserBriefVo user;

    /** 角色列表（role_code/role_name/data_scope） */
    @Schema(description = "角色列表（role_code/role_name/data_scope）")
    private List<AdminRoleItemVo> roles;

    /** 菜单树（directory/menu/button 层级结构） */
    @Schema(description = "菜单树（directory/menu/button 层级结构）")
    private List<AdminMenuNodeVo> menus;

    /** 按钮级权限码全集（permission_code 去重排序） */
    @Schema(description = "按钮级权限码全集（permission_code 去重排序）")
    private List<String> permissionCodes;
}
