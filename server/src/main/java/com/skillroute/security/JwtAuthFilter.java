package com.skillroute.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillroute.constant.ErrorCode;
import com.skillroute.utils.JwtUtil;
import com.skillroute.domain.entity.R;
import com.skillroute.redis.SessionService;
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
 * JWT 认证过滤器（04 §2.6）：
 * - 无 Bearer 头 → 放行，匿名访问受保护资源由认证入口统一回 401 code=10001；
 * - 带 token → 验签 + 端别匹配（双端串用/伪造 → 401 code=10002）+ Redis 会话存在性校验；
 * - 登出接口（/auth/logout）跳过会话存在性校验（契约：重复登出幂等成功）。
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final SessionService sessionService;
    private final ObjectMapper objectMapper;

    /**
     * JWT 认证过滤：无 Bearer 放行、验签与端别匹配（双端串用 401 10002）、Redis 会话存在性校验（登出接口除外）
     * @param request 当前 HTTP 请求
     * @param response 当前 HTTP 响应（认证失败时写入 401 JSON）
     * @param chain 过滤器链（认证通过后继续执行）
     * @throws ServletException 过滤链执行中的容器异常
     * @throws IOException 401 响应 JSON 写出异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        String side = sideOf(path);
        if (side == null) {
            // 无端别路径（文档等）不走用户 JWT 校验
            chain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        try {
            JwtUtil.ParsedToken parsed = jwtService.parse(token);
            if (!side.equals(parsed.side())) {
                // 双端 token 互不可用（D3，401 10002）
                writeUnauthorized(response, ErrorCode.TOKEN_INVALID, "token 无效或已过期");
                return;
            }
            boolean isLogout = path.endsWith("/auth/logout");
            if (!isLogout && !sessionService.exists(parsed.side(), parsed.jti())) {
                // 会话已失效（登出/禁用即时失效，C4）
                writeUnauthorized(response, ErrorCode.TOKEN_INVALID, "token 无效或已过期");
                return;
            }
            AuthUser user = new AuthUser(parsed.side(), parsed.userId(), parsed.username(), parsed.jti());
            var authentication = new UsernamePasswordAuthenticationToken(
                    user, null, List.of(new SimpleGrantedAuthority("ROLE_" + side.toUpperCase())));
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            chain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            writeUnauthorized(response, ErrorCode.TOKEN_INVALID, "token 无效或已过期");
        }
    }

    /** 按路径前缀判定端别（04 §1.1）；非双端路径返回 null */
    private String sideOf(String path) {
        if (path.startsWith("/api/admin/")) {
            return JwtService.SIDE_ADMIN;
        }
        if (path.startsWith("/api/student/")) {
            return JwtService.SIDE_STUDENT;
        }
        return null;
    }

    /**
     * 写出 401 统一响应（真实 HTTP 状态码 + 稳定业务码，04 §2.2）
     * @param response 待写入 401 的响应对象
     * @param code 业务错误码（10001 未登录 / 10002 token 无效）
     * @param message 面向用户的错误提示
     * @throws IOException 响应写出 IO 异常
     */
    private void writeUnauthorized(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(R.fail(code, message)));
    }
}
