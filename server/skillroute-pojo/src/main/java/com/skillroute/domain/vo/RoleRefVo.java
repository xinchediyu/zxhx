package com.skillroute.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 角色引用（role_code/role_name）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoleRefVo {

    /** 角色编码 */
    @Schema(description = "角色编码")
    private String roleCode;

    /** 角色名称 */
    @Schema(description = "角色名称")
    private String roleName;
}
