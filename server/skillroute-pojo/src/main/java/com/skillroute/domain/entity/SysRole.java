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
 * 角色（表 sys_role，03 账号域 RBAC）。
 */
@TableName("sys_role")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "角色")
public class SysRole {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 角色编码（全局唯一 uk_sysr_code，创建后不可改） */
    @Schema(description = "角色编码（全局唯一 uk_sysr_code，创建后不可改）")
    private String roleCode;
    /** 角色名称（如 超级管理员） */
    @Schema(description = "角色名称（如 超级管理员）")
    private String roleName;
    /** 数据范围：all=全部 own=仅本人相关（BR-SYS-04，演示期默认全量） */
    @Schema(description = "数据范围：all=全部 own=仅本人相关（BR-SYS-04，演示期默认全量）")
    private String dataScope;
    /** 角色职责描述（选填） */
    @Schema(description = "角色职责描述（选填）")
    private String description;
    /** 角色状态：1=正常 2=停用（EnableStatus） */
    @Schema(description = "角色状态：1=正常 2=停用")
    private EnableStatus status;
    /** 逻辑删除：0=未删除 1=已删除（B 类占用，绑定用户经 confirm 解绑语义） */
    @Schema(description = "逻辑删除：0=未删除 1=已删除（B 类占用，绑定用户经 confirm 解绑语义）")
    private Integer deleted;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
