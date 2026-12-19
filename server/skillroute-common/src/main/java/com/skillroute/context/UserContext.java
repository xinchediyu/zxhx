package com.skillroute.context;

/**
 * 登录态上下文（ThreadLocal）：JWT 过滤器在请求入口写入，切面/门禁等非 Controller 层统一读取，
 * 请求结束由过滤器清理，避免线程复用导致上下文串数据。
 */
public final class UserContext {

    private static final ThreadLocal<AuthUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    /**
     * 写入当前请求的登录态主体（JWT 过滤器调用）。
     *
     * @param user 登录态主体
     */
    public static void set(AuthUser user) {
        HOLDER.set(user);
    }

    /**
     * 读取登录态主体。
     *
     * @return 登录态主体；未登录返回 null（调用方自行判空兜底）
     */
    public static AuthUser get() {
        return HOLDER.get();
    }

    /**
     * 清理上下文（JWT 过滤器在请求结束时调用）。
     */
    public static void clear() {
        HOLDER.remove();
    }
}
