package com.skillroute.service.auth.dto;

import com.skillroute.infrastructure.entity.Student;

import java.time.LocalDateTime;

/**
 * C 端登录态载荷（C-A1-01/02 响应 data）。
 */
public record StudentLoginResponse(
        String token,
        long expiresIn,
        StudentBrief student) {

    /** 登录态学员安全字段（不含 password_hash，api-rules 4.3） */
    public record StudentBrief(
            Long id,
            String username,
            String email,
            String avatarUrl,
            String gender,
            String status,
            Boolean guideCompleted,
            Boolean memoryEnabled) {

        public static StudentBrief of(Student s) {
            return new StudentBrief(s.getId(), s.getUsername(), s.getEmail(), s.getAvatarUrl(),
                    s.getGender(), s.getStatus(), s.getGuideCompleted(), s.getMemoryEnabled());
        }
    }

    /** profile 响应（C-A1-04）：登录态字段 + 最近登录 + 统计卡 */
    public record Profile(
            Long id,
            String username,
            String email,
            String avatarUrl,
            String gender,
            String status,
            Boolean guideCompleted,
            Boolean memoryEnabled,
            LocalDateTime lastLoginAt,
            Stats stats) {

        public record Stats(long practiceCount, long interviewCount, long wrongCount) {
        }
    }
}
