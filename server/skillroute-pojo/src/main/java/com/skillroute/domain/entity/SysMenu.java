package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 菜单/按钮权限（表 sys_menu，树形，03 账号域）。
 */
@TableName("sys_menu")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "菜单/按钮权限")
public class SysMenu {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 父级菜单 ID（0=根节点，树形目录） */
    @Schema(description = "父级菜单 ID（0=根节点，树形目录）")
    private Long parentId;
    /** 菜单/按钮名称 */
    @Schema(description = "菜单/按钮名称")
    private String menuName;
    /** 节点类型：directory=目录 menu=菜单 button=按钮 */
    @Schema(description = "节点类型：directory=目录 menu=菜单 button=按钮")
    private String menuType;
    /** 按钮权限码（如 question:audit；全局唯一 uk_sysm_permission 含已删占用，目录/菜单可空） */
    @Schema(description = "按钮权限码（如 question:audit；全局唯一 uk_sysm_permission 含已删占用，目录/菜单可空）")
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
    /** 是否可见：0=隐藏 1=显示 */
    @Schema(description = "是否可见：0=隐藏 1=显示")
    private Boolean visible;
    /** 状态：1=正常 2=停用（EnableStatus） */
    @Schema(description = "状态：1=正常 2=停用")
    private EnableStatus status;
    /** 逻辑删除：0=未删除 1=已删除 */
    @Schema(description = "逻辑删除：0=未删除 1=已删除")
    private Integer deleted;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
