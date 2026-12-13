package com.skillroute.security;

/**
 * 登录态主体（放入 SecurityContext，controller 经 @AuthenticationPrincipal 取用）。
 *
 * @param side    端别：student / admin（D3 双端独立）
 * @param userId  用户 ID（student.id 或 sys_user.id）
 * @param username 登录账号
 * @param jti     token 唯一 ID（Redis 会话 key 组成部分）
 */
public record AuthUser(String side, Long userId, String username, String jti) {
}
