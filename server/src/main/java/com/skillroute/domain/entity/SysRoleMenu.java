package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色-菜单关联（表 sys_role_menu）。
 */
@TableName("sys_role_menu")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "角色-菜单关联")
public class SysRoleMenu {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 角色 ID（逻辑关联 sys_role.id） */
    @Schema(description = "角色 ID（逻辑关联 sys_role.id）")
    private Long roleId;
    /** 菜单 ID（逻辑关联 sys_menu.id） */
    @Schema(description = "菜单 ID（逻辑关联 sys_menu.id）")
    private Long menuId;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
}
