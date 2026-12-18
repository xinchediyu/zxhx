package com.skillroute.aspect;

import com.skillroute.exception.BizException;
import com.skillroute.constant.ErrorCode;
import com.skillroute.redis.AdminContextCacheService;
import com.skillroute.security.AuthUser;
import com.skillroute.annotation.RequirePermission;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 按钮级 RBAC 切面（04 §2.6，X2）：
 * 校验 @RequirePermission 声明的权限码（经 AdminContextCacheService 缓存读取），
 * 无权限 → 403 code=40001；未登录由 Security 链统一 401，不在此处理。
 */
@Aspect
@Component
public class PermissionAspect {

    private final AdminContextCacheService adminContextCache;

    public PermissionAspect(AdminContextCacheService adminContextCache) {
        this.adminContextCache = adminContextCache;
    }

    /**
     * 校验 @RequirePermission 声明的权限码（经 AdminContextCacheService 缓存读取）。
     *
     * @param requirePermission 方法上的权限注解（如 user:create）
     * @throws BizException 未登录 401 code=10001；无权限 403 code=40001
     */
    @Before("@annotation(requirePermission)")
    public void checkPermission(RequirePermission requirePermission) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser user)) {
            throw new BizException(ErrorCode.NOT_LOGIN, HttpStatus.UNAUTHORIZED, "未登录");
        }
        boolean hasPermission = adminContextCache.get(user.userId())
                .permissionCodes().contains(requirePermission.value());
        if (!hasPermission) {
            throw new BizException(ErrorCode.NO_PERMISSION, HttpStatus.FORBIDDEN, "无接口权限");
        }
    }
}
