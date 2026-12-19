package com.skillroute.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B 端登录态载荷（B-B12-01 响应 data）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminLoginVo {

    /** 后台端 JWT（Bearer，D3 双端独立） */
    @Schema(description = "后台端 JWT（Bearer，D3 双端独立）")
    private String token;

    /** token 有效时长（秒），与 Redis 会话 TTL 同步 */
    @Schema(description = "token 有效时长（秒），与 Redis 会话 TTL 同步")
    private long expiresIn;

    /** 首登改密标记（true=仅放行改密/登出，写操作 403 code=10005，BR-SYS-01） */
    @Schema(description = "首登改密标记（true=仅放行改密/登出，写操作 403 code=10005，BR-SYS-01）")
    private Boolean mustChangePassword;

    /** 当前登录用户安全字段（不含 password_hash） */
    @Schema(description = "当前登录用户安全字段（不含 password_hash）")
    private AdminUserBriefVo user;
}
