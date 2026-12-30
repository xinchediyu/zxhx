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
 * 后台用户（表 sys_user，03 账号域）。deleted 语义=0/1（删除后占用，可恢复）。
 */
@TableName("sys_user")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "后台用户")
public class SysUser {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 登录账号（全局唯一 uk_sysu_username，含已删行占用） */
    @Schema(description = "登录账号（全局唯一 uk_sysu_username，含已删行占用）")
    private String username;
    /** 密码哈希（BCrypt 加盐，新增/重置默认密码 123456） */
    @Schema(description = "密码哈希（BCrypt 加盐，新增/重置默认密码 123456）")
    private String passwordHash;
    /** 昵称/姓名（展示用） */
    @Schema(description = "昵称/姓名（展示用）")
    private String nickname;
    /** 账号状态：1=正常 2=已禁用（禁用即撤销全部后台会话，EnableStatus） */
    @Schema(description = "账号状态：1=正常 2=已禁用（禁用即撤销全部后台会话）")
    private EnableStatus status;
    /** 首登改密标记：1=须先改密（写操作 403 code=10005，BR-SYS-01） */
    @Schema(description = "首登改密标记：1=须先改密（写操作 403 code=10005，BR-SYS-01）")
    private Boolean mustChangePassword;
    /** 最近登录时间（UTC） */
    @Schema(description = "最近登录时间（UTC）")
    private LocalDateTime lastLoginAt;
    /** 逻辑删除：0=未删除 1=已删除（B 类占用可恢复，B-B12-09） */
    @Schema(description = "逻辑删除：0=未删除 1=已删除（B 类占用可恢复，B-B12-09）")
    private Integer deleted;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
