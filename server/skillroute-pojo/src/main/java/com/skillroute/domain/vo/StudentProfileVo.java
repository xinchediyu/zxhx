package com.skillroute.domain.vo;

import com.skillroute.enums.EnableStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * profile 响应（C-A1-04）：登录态字段 + 最近登录 + 统计卡。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentProfileVo {

    /** 学员 ID */
    @Schema(description = "学员 ID")
    private Long id;

    /** 登录账号 */
    @Schema(description = "登录账号")
    private String username;

    /** 邮箱（选填） */
    @Schema(description = "邮箱（选填）")
    private String email;

    /** 头像 URL */
    @Schema(description = "头像 URL")
    private String avatarUrl;

    /** 性别：male/female/secret */
    @Schema(description = "性别：male/female/secret")
    private String gender;

    /** 账号状态：1=正常/2=禁用 */
    @Schema(description = "账号状态：1=正常/2=禁用")
    private EnableStatus status;

    /** 新手引导完成标记 */
    @Schema(description = "新手引导完成标记")
    private Boolean guideCompleted;

    /** 跨会话记忆开关 */
    @Schema(description = "跨会话记忆开关")
    private Boolean memoryEnabled;

    /** 最近登录时间（UTC） */
    @Schema(description = "最近登录时间（UTC）")
    private LocalDateTime lastLoginAt;

    /** 统计卡（计算字段，不落表） */
    @Schema(description = "统计卡（计算字段，不落表）")
    private StudentStatsVo stats;
}
