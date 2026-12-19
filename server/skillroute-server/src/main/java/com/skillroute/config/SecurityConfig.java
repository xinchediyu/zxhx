package com.skillroute.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import com.skillroute.security.AdminJwtAuthFilter;
import com.skillroute.security.MustChangePasswordFilter;
import com.skillroute.security.StudentJwtAuthFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * 安全链（02 §3.3 接入层 / 04 §2.6）：
 * - 双端独立 JWT（AdminJwtAuthFilter / StudentJwtAuthFilter 分端拦截）+ 无状态会话（会话状态在 Redis）；
 * - 访客匿名放行清单（FR-AUTH-05）；
 * - 未认证 401 code=10001、无权限 403 code=40001（真实状态码，04 §2.2）。
 * X2 批 1 已落地：锁定（LoginLockManager）、频控（RateLimitManager）、
 * 按钮级 RBAC（@RequirePermission 切面）、首登改密门禁（MustChangePasswordFilter）。
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * BCrypt（种子哈希为 $2b$10$... 无前缀，须显式 BCryptPasswordEncoder；
     * Spring 默认 DelegatingPasswordEncoder 要求 {bcrypt} 前缀不匹配）。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 安全过滤链：无状态会话 + 双端独立 JWT（管理端/学员端各一个过滤器）+ 首登改密门禁（MustChangePasswordFilter），
     * 访客匿名放行清单与 401/403 JSON 响应见 04 §2.6/§2.2。
     *
     * @param http                    Spring Security 配置入口
     * @param adminJwtAuthFilter      管理端 JWT 认证过滤器（仅 /api/admin/**）
     * @param studentJwtAuthFilter    学员端 JWT 认证过滤器（仅 /api/student/**）
     * @param mustChangePasswordFilter 首登改密门禁过滤器（JWT 之后执行）
     * @param objectMapper            错误响应 JSON 序列化
     * @return 过滤链构建结果
     * @throws Exception 构建异常
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AdminJwtAuthFilter adminJwtAuthFilter,
                                                   StudentJwtAuthFilter studentJwtAuthFilter,
                                                   MustChangePasswordFilter mustChangePasswordFilter,
                                                   ObjectMapper objectMapper) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // CORS 预检
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // ---- 访客匿名放行清单（04 §2.6，FR-AUTH-05）----
                        .requestMatchers(
                                "/api/student/auth/login",
                                "/api/student/auth/register",
                                "/api/student/auth/password/code",
                                "/api/student/auth/password/reset").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/student/home",
                                "/api/student/home/**",
                                "/api/student/routes",
                                "/api/student/routes/**",
                                "/api/student/courses/**").permitAll()
                        .requestMatchers("/api/admin/auth/login").permitAll()
                        // ---- 接口文档 ----
                        .requestMatchers("/doc.html", "/webjars/**", "/swagger-ui/**",
                                "/swagger-ui.html", "/v3/api-docs/**", "/swagger-resources/**").permitAll()
                        // ---- 其余全部需登录（含双端 me/profile）----
                        .anyRequest().authenticated())
                .exceptionHandling(eh -> eh
                        .authenticationEntryPoint(jsonEntryPoint(objectMapper))
                        .accessDeniedHandler(jsonAccessDenied(objectMapper)))
                .addFilterBefore(adminJwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(studentJwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                // 首登改密门禁（BR-SYS-01，X2）：须在两端 JWT 认证之后执行
                .addFilterAfter(mustChangePasswordFilter, StudentJwtAuthFilter.class);
        return http.build();
    }

    /** 未认证（匿名访问受保护资源）：401 code=10001 */
    private AuthenticationEntryPoint jsonEntryPoint(ObjectMapper mapper) {
        return (request, response, authException) ->
                writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                        mapper.writeValueAsString(R.fail(ErrorCode.NOT_LOGIN, "未登录")));
    }

    /** 已认证但无权限（阶段 2 批 1 RBAC 触发）：403 code=40001 */
    private AccessDeniedHandler jsonAccessDenied(ObjectMapper mapper) {
        return (request, response, accessDeniedException) ->
                writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                        mapper.writeValueAsString(R.fail(ErrorCode.NO_PERMISSION, "无接口权限")));
    }

    private void writeJson(HttpServletResponse response, int status, String body) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(body);
    }

    /** 开发态 CORS（vite dev proxy 同源为主，直连 8080 调试兜底） */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("http://localhost:*", "http://127.0.0.1:*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
