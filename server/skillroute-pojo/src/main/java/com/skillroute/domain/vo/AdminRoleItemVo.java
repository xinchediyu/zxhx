package com.skillroute.domain.vo;

import com.skillroute.domain.entity.SysRole;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 角色摘要（role_code/role_name/data_scope，04 B-B12-03）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminRoleItemVo {

    /** 角色编码（如 super_admin） */
    @Schema(description = "角色编码（如 super_admin）")
    private String roleCode;

    /** 角色名称（如 超级管理员） */
    @Schema(description = "角色名称（如 超级管理员）")
    private String roleName;

    /** 数据范围：all=全部 own=仅本人相关（BR-SYS-04） */
    @Schema(description = "数据范围：all=全部 own=仅本人相关（BR-SYS-04）")
    private String dataScope;

    /**
     * 由角色实体装配角色摘要。
     *
     * @param r 角色实体
     * @return 角色摘要
     */
    public static AdminRoleItemVo of(SysRole r) {
        return new AdminRoleItemVo(r.getRoleCode(), r.getRoleName(), r.getDataScope());
    }
}
