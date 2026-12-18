package com.skillroute.domain.dto;

import com.skillroute.domain.entity.Student;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * C 端登录态载荷（C-A1-01/02 响应 data）。
 */
public record StudentLoginResponse(
        /** 学员端 JWT（Bearer，D3 双端独立，与后台端互不可用） */
        @Schema(description = "学员端 JWT（Bearer，D3 双端独立，与后台端互不可用）")
        String token,

        /** token 有效时长（秒），与 Redis 会话 TTL 同步 */
        @Schema(description = "token 有效时长（秒），与 Redis 会话 TTL 同步")
        long expiresIn,

        /** 学员安全字段（不含 password_hash，api-rules 4.3） */
        @Schema(description = "学员安全字段（不含 password_hash，api-rules 4.3）")
        StudentBrief student) {

    /**
     * 登录态学员安全字段（不含 password_hash，api-rules 4.3）。
     */
    public record StudentBrief(
            /** 学员 ID */
            @Schema(description = "学员 ID")
            Long id,

            /** 登录账号（与展示名为同一字段，全局唯一） */
            @Schema(description = "登录账号（与展示名为同一字段，全局唯一）")
            String username,

            /** 邮箱（选填，全局唯一，找回密码依据） */
            @Schema(description = "邮箱（选填，全局唯一，找回密码依据）")
            String email,

            /** 头像 URL（OSS，JPG/PNG ≤2MB，FR-AUTH-04） */
            @Schema(description = "头像 URL（OSS，JPG/PNG ≤2MB，FR-AUTH-04）")
            String avatarUrl,

            /** 性别：male/female/secret（默认 secret） */
            @Schema(description = "性别：male/female/secret（默认 secret）")
            String gender,

            /** 账号状态：active=正常 disabled=已禁用（禁用 token 立即失效） */
            @Schema(description = "账号状态：active=正常 disabled=已禁用（禁用 token 立即失效）")
            String status,

            /** 新手引导完成标记：false=未完成 true=已完成（P1） */
            @Schema(description = "新手引导完成标记：false=未完成 true=已完成（P1）")
            Boolean guideCompleted,

            /** 跨会话记忆开关：false=关闭 true=开启（P1，默认开） */
            @Schema(description = "跨会话记忆开关：false=关闭 true=开启（P1，默认开）")
            Boolean memoryEnabled) {

        /** 由学员实体装配登录态安全字段 */
        public static StudentBrief of(Student s) {
            return new StudentBrief(s.getId(), s.getUsername(), s.getEmail(), s.getAvatarUrl(),
                    s.getGender(), s.getStatus(), s.getGuideCompleted(), s.getMemoryEnabled());
        }
    }

    /**
     * profile 响应（C-A1-04）：登录态字段 + 最近登录 + 统计卡。
     */
    public record Profile(
            /** 学员 ID */
            @Schema(description = "学员 ID")
            Long id,

            /** 登录账号 */
            @Schema(description = "登录账号")
            String username,

            /** 邮箱（选填） */
            @Schema(description = "邮箱（选填）")
            String email,

            /** 头像 URL */
            @Schema(description = "头像 URL")
            String avatarUrl,

            /** 性别：male/female/secret */
            @Schema(description = "性别：male/female/secret")
            String gender,

            /** 账号状态：active/disabled */
            @Schema(description = "账号状态：active/disabled")
            String status,

            /** 新手引导完成标记 */
            @Schema(description = "新手引导完成标记")
            Boolean guideCompleted,

            /** 跨会话记忆开关 */
            @Schema(description = "跨会话记忆开关")
            Boolean memoryEnabled,

            /** 最近登录时间（UTC） */
            @Schema(description = "最近登录时间（UTC）")
            LocalDateTime lastLoginAt,

            /** 统计卡（计算字段，不落表） */
            @Schema(description = "统计卡（计算字段，不落表）")
            Stats stats) {

        /**
         * 统计卡计算字段（04：不落表，应用层聚合）。
         */
        public record Stats(
                /** 练习题数（已交卷会话数） */
                @Schema(description = "练习题数（已交卷会话数）")
                long practiceCount,

                /** 面试数（completed 会话数） */
                @Schema(description = "面试数（completed 会话数）")
                long interviewCount,

                /** 错题数（weak 条数） */
                @Schema(description = "错题数（weak 条数）")
                long wrongCount) {
        }
    }
}
