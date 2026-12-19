package com.skillroute.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-17 菜单新增（parent_id 根=0；button 建议带 permission_code）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateMenuDto {

    /** 父级菜单 ID（必填；0=顶层根节点，非 0 须存在且未删除） */
    @Schema(description = "父级菜单 ID（必填；0=顶层根节点，非 0 须存在且未删除）")
    @NotNull(message = "父级 ID 不能为空")
    private Long parentId;

    /** 菜单/按钮名称（必填，≤50 位） */
    @Schema(description = "菜单/按钮名称（必填，≤50 位）")
    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 50, message = "菜单名称长度不能超过 50 位")
    private String menuName;

    /** 节点类型（必填）：directory/menu/button */
    @Schema(description = "节点类型（必填）：directory/menu/button")
    @NotBlank(message = "菜单类型不能为空")
    @Pattern(regexp = "directory|menu|button", message = "菜单类型取值须为 directory/menu/button")
    private String menuType;

    /** 按钮权限码（选填，全局唯一；button 节点建议必填） */
    @Schema(description = "按钮权限码（选填，全局唯一；button 节点建议必填）")
    @Size(max = 100, message = "权限码长度不能超过 100 位")
    private String permissionCode;

    /** 前端路由路径（选填；按钮通常为空） */
    @Schema(description = "前端路由路径（选填；按钮通常为空）")
    @Size(max = 200, message = "路由长度不能超过 200 位")
    private String path;

    /** 图标标识（选填） */
    @Schema(description = "图标标识（选填）")
    @Size(max = 50, message = "图标长度不能超过 50 位")
    private String icon;

    /** 排序号（选填，默认 0，同级升序） */
    @Schema(description = "排序号（选填，默认 0，同级升序）")
    private Integer sortOrder;

    /** 是否可见（选填，默认 true） */
    @Schema(description = "是否可见（选填，默认 true）")
    private Boolean visible;

    /** 状态（选填，默认 active）：active/disabled */
    @Schema(description = "状态（选填，默认 active）：active/disabled")
    @Pattern(regexp = "active|disabled", message = "状态取值须为 active 或 disabled")
    private String status;
}
