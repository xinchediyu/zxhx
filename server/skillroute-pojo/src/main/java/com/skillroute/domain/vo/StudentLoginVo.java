package com.skillroute.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * C 端登录态载荷（C-A1-01/02 响应 data）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentLoginVo {

    /** 学员端 JWT（Bearer，D3 双端独立，与后台端互不可用） */
    @Schema(description = "学员端 JWT（Bearer，D3 双端独立，与后台端互不可用）")
    private String token;

    /** token 有效时长（秒），与 Redis 会话 TTL 同步 */
    @Schema(description = "token 有效时长（秒），与 Redis 会话 TTL 同步")
    private long expiresIn;

    /** 学员安全字段（不含 password_hash，api-rules 4.3） */
    @Schema(description = "学员安全字段（不含 password_hash，api-rules 4.3）")
    private StudentBriefVo student;
}
