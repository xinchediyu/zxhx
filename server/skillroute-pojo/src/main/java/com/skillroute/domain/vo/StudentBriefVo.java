package com.skillroute.domain.vo;

import com.skillroute.domain.entity.Student;
import com.skillroute.enums.EnableStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 登录态学员安全字段（不含 password_hash，api-rules 4.3）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentBriefVo {

    /** 学员 ID */
    @Schema(description = "学员 ID")
    private Long id;

    /** 登录账号（与展示名为同一字段，全局唯一） */
    @Schema(description = "登录账号（与展示名为同一字段，全局唯一）")
    private String username;

    /** 邮箱（选填，全局唯一，找回密码依据） */
    @Schema(description = "邮箱（选填，全局唯一，找回密码依据）")
    private String email;

    /** 头像 URL（OSS，JPG/PNG ≤2MB，FR-AUTH-04） */
    @Schema(description = "头像 URL（OSS，JPG/PNG ≤2MB，FR-AUTH-04）")
    private String avatarUrl;

    /** 性别：male/female/secret（默认 secret） */
    @Schema(description = "性别：male/female/secret（默认 secret）")
    private String gender;

    /** 账号状态：1=正常 2=已禁用（禁用 token 立即失效，EnableStatus） */
    @Schema(description = "账号状态：1=正常 2=已禁用（禁用 token 立即失效）")
    private EnableStatus status;

    /** 新手引导完成标记：false=未完成 true=已完成（P1） */
    @Schema(description = "新手引导完成标记：false=未完成 true=已完成（P1）")
    private Boolean guideCompleted;

    /** 跨会话记忆开关：false=关闭 true=开启（P1，默认开） */
    @Schema(description = "跨会话记忆开关：false=关闭 true=开启（P1，默认开）")
    private Boolean memoryEnabled;

    /**
     * 由学员实体装配登录态安全字段。
     *
     * @param s 学员实体
     * @return 登录态安全字段
     */
    public static StudentBriefVo of(Student s) {
        return new StudentBriefVo(s.getId(), s.getUsername(), s.getEmail(), s.getAvatarUrl(),
                s.getGender(), s.getStatus(), s.getGuideCompleted(), s.getMemoryEnabled());
    }
}
