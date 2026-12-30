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
 * 学员（表 student，03 账号域）。deleted 语义=存本行 id（0=未删除），
 * 查询显式带 deleted=0（不走 @TableLogic，两种 deleted 语义见 03 附录 A）。
 */
@TableName("student")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "学员")
public class Student {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 登录账号（全局唯一，与展示名为同一字段，FR-AUTH-01 拍板） */
    @Schema(description = "登录账号（全局唯一，与展示名为同一字段，FR-AUTH-01 拍板）")
    private String username;
    /** 密码哈希（BCrypt 加盐存储，任何接口不回显） */
    @Schema(description = "密码哈希（BCrypt 加盐存储，任何接口不回显）")
    private String passwordHash;
    /** 邮箱（选填，全局唯一，找回密码依据） */
    @Schema(description = "邮箱（选填，全局唯一，找回密码依据）")
    private String email;
    /** 头像 URL（OSS，JPG/PNG 不超过 2MB） */
    @Schema(description = "头像 URL（OSS，JPG/PNG 不超过 2MB）")
    private String avatarUrl;
    /** 性别：male=男 female=女 secret=保密（默认 secret） */
    @Schema(description = "性别：male=男 female=女 secret=保密（默认 secret）")
    private String gender;
    /** 账号状态：1=正常 2=已禁用（禁用 token 立即失效，EnableStatus） */
    @Schema(description = "账号状态：1=正常 2=已禁用（禁用 token 立即失效）")
    private EnableStatus status;
    /** 新手引导完成标记：0=未完成 1=已完成（P1） */
    @Schema(description = "新手引导完成标记：0=未完成 1=已完成（P1）")
    private Boolean guideCompleted;
    /** 跨会话记忆开关：0=关闭 1=开启（P1，默认开） */
    @Schema(description = "跨会话记忆开关：0=关闭 1=开启（P1，默认开）")
    private Boolean memoryEnabled;
    /** 最近登录时间（UTC） */
    @Schema(description = "最近登录时间（UTC）")
    private LocalDateTime lastLoginAt;
    /** 逻辑删除：存本行 id（0=未删除），释放业务唯一键允许重建，查询显式带 deleted=0 */
    @Schema(description = "逻辑删除：存本行 id（0=未删除），释放业务唯一键允许重建，查询显式带 deleted=0")
    private Long deleted;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
