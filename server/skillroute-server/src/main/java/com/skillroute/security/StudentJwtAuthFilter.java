package com.skillroute.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillroute.constant.ErrorCode;
import com.skillroute.context.AuthUser;
import com.skillroute.context.UserContext;
import com.skillroute.result.R;
import com.skillroute.redis.SessionManager;
import com.skillroute.utils.JwtUtil;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 学员端 JWT 认证过滤器（04 §2.6，仅拦截 /api/student/**）：
 * - 无 Bearer 头 → 放行，匿名访问受保护资源由认证入口统一回 401 code=10001；
 * - 带 token → 验签 + 端别必须为 student（后台端 token 串用 → 401 code=10002）+ Redis 会话存在性校验；
 * - 登出接口（/auth/logout）跳过会话存在性校验（契约：重复登出幂等成功）；
 * - 认证通过写入 UserContext（ThreadLocal）与 SecurityContext，请求结束清理 UserContext。
 */
@Component
@RequiredArgsConstructor
public class StudentJwtAuthFilter extends OncePerRequestFilter {

    /** 学员端路径前缀（04 §1.1） */
    private static final String STUDENT_PATH_PREFIX = "/api/student/";

    private final JwtService jwtService;
    private final SessionManager sessionManager;
    private final ObjectMapper objectMapper;

    /**
     * 学员端 JWT 认证：非 student 路径直接放行；验签与端别匹配（串用 401 10002）、Redis 会话校验（登出除外）
     *
     * @param request  当前 HTTP 请求
     * @param response 当前 HTTP 响应（认证失败时写入 401 JSON）
     * @param chain    过滤器链（认证通过后继续执行）
     * @throws ServletException 过滤链执行中的容器异常
     * @throws IOException      401 响应 JSON 写出异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith(STUDENT_PATH_PREFIX)) {
            // 非学员端路径交由管理端过滤器/匿名链处理
            chain.doFilter(request, response);
            return;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        JwtUtil.ParsedToken parsed;
        try {
            parsed = jwtService.parse(token);
            if (!JwtService.SIDE_STUDENT.equals(parsed.side())) {
                // 后台端 token 串用学员端接口（D3，401 10002）
                writeUnauthorized(response, ErrorCode.TOKEN_INVALID, "token 无效或已过期");
                return;
            }
            boolean isLogout = path.endsWith("/auth/logout");
            if (!isLogout && !sessionManager.exists(JwtService.SIDE_STUDENT, parsed.jti())) {
                // 会话已失效（登出/禁用即时失效，C4）
                writeUnauthorized(response, ErrorCode.TOKEN_INVALID, "token 无效或已过期");
                return;
            }
        } catch (JwtException | IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            writeUnauthorized(response, ErrorCode.TOKEN_INVALID, "token 无效或已过期");
            return;
        }

        AuthUser user = new AuthUser(parsed.side(), parsed.userId(), parsed.username(), parsed.jti());
        var authentication = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserContext.set(user);
        try {
            chain.doFilter(request, response);
        } finally {
            // 避免线程复用导致上下文串数据
            UserContext.clear();
        }
    }

    /**
     * 写出 401 统一响应（真实 HTTP 状态码 + 稳定业务码，04 §2.2）
     *
     * @param response 待写入 401 的响应对象
     * @param code     业务错误码（10001 未登录 / 10002 token 无效）
     * @param message  面向用户的错误提示
     * @throws IOException 响应写出 IO 异常
     */
    private void writeUnauthorized(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(R.fail(code, message)));
    }
}
