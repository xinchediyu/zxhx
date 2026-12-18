package com.skillroute.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillroute.constant.ErrorCode;
import com.skillroute.domain.entity.R;
import com.skillroute.redis.AdminContextCacheService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * 首次登录改密门禁（04 §2.6，BR-SYS-01，X2）：
 * must_change_password=1 的后台用户，除改密与登出外，其余写操作一律 403 code=10005。
 * 放行清单：GET 全放行（只读查询）、/api/admin/auth/password、/api/admin/auth/logout。
 */
@Component
public class MustChangePasswordFilter extends OncePerRequestFilter {

    private static final Set<String> WRITE_WHITELIST = Set.of(
            "/api/admin/auth/password",
            "/api/admin/auth/logout");

    private final AdminContextCacheService adminContextCache;
    private final ObjectMapper objectMapper;

    public MustChangePasswordFilter(AdminContextCacheService adminContextCache, ObjectMapper objectMapper) {
        this.adminContextCache = adminContextCache;
        this.objectMapper = objectMapper;
    }

    /**
     * 首登改密门禁：must_change_password=1 的后台写操作除改密/登出外一律 403 code=10005（BR-SYS-01）
     * @param request 当前 HTTP 请求
     * @param response 门禁拒绝时写入 403 JSON 的响应对象
     * @param chain 过滤器链（放行时继续执行）
     * @throws ServletException 过滤链执行中的容器异常
     * @throws IOException 403 响应 JSON 写出异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        String method = request.getMethod();
        boolean isRead = "GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method);

        if (path.startsWith("/api/admin/") && !isRead && !WRITE_WHITELIST.contains(path)) {
            var authentication = org.springframework.security.core.context.SecurityContextHolder
                    .getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof AuthUser user
                    && JwtService.SIDE_ADMIN.equals(user.side())) {
                if (adminContextCache.get(user.userId()).mustChangePassword()) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write(objectMapper.writeValueAsString(
                            R.fail(ErrorCode.ACCOUNT_DISABLED, "请先修改密码")));
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }
}
