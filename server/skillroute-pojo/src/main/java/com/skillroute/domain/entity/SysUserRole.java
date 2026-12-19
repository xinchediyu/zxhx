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
 * 用户-角色关联（表 sys_user_role，逻辑外键无物理约束，database-rules 4.2）。
 */
@TableName("sys_user_role")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户-角色关联")
public class SysUserRole {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 用户 ID（逻辑关联 sys_user.id） */
    @Schema(description = "用户 ID（逻辑关联 sys_user.id）")
    private Long userId;
    /** 角色 ID（逻辑关联 sys_role.id） */
    @Schema(description = "角色 ID（逻辑关联 sys_role.id）")
    private Long roleId;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
}
