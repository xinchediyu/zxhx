package com.skillroute.domain.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-18 菜单修改（同新增可选字段；防父级指向自身或子孙）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateMenuDto {

    /** 父级菜单 ID（选填；改父级时防环校验） */
    @Schema(description = "父级菜单 ID（选填；改父级时防环校验）")
    private Long parentId;

    /** 菜单/按钮名称（选填） */
    @Schema(description = "菜单/按钮名称（选填）")
    @Size(max = 50, message = "菜单名称长度不能超过 50 位")
    private String menuName;

    /** 节点类型（选填）：directory/menu/button */
    @Schema(description = "节点类型（选填）：directory/menu/button")
    @Pattern(regexp = "directory|menu|button", message = "菜单类型取值须为 directory/menu/button")
    private String menuType;

    /** 按钮权限码（选填，全局唯一校验时排除自身） */
    @Schema(description = "按钮权限码（选填，全局唯一校验时排除自身）")
    @Size(max = 100, message = "权限码长度不能超过 100 位")
    private String permissionCode;

    /** 前端路由路径（选填） */
    @Schema(description = "前端路由路径（选填）")
    @Size(max = 200, message = "路由长度不能超过 200 位")
    private String path;

    /** 图标标识（选填） */
    @Schema(description = "图标标识（选填）")
    @Size(max = 50, message = "图标长度不能超过 50 位")
    private String icon;

    /** 排序号（选填） */
    @Schema(description = "排序号（选填）")
    private Integer sortOrder;

    /** 是否可见（选填） */
    @Schema(description = "是否可见（选填）")
    private Boolean visible;

    /** 状态（选填）：active/disabled */
    @Schema(description = "状态（选填）：active/disabled")
    @Pattern(regexp = "active|disabled", message = "状态取值须为 active 或 disabled")
    private String status;
}
