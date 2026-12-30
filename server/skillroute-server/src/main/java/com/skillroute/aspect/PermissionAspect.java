package com.skillroute.aspect;

import com.skillroute.redis.AdminContextCacheManager;
import com.skillroute.context.AuthUser;
import com.skillroute.context.UserContext;
import com.skillroute.annotation.RequirePermission;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;
import com.skillroute.constant.AuthMessageConstant;
import com.skillroute.exception.NoPermissionException;
import com.skillroute.exception.NotLoginException;

/**
 * 按钮级 RBAC 切面（04 §2.6，X2）：
 * 校验 @RequirePermission 声明的权限码（经 AdminContextCacheManager 缓存读取），
 * 无权限 → 403 code=40001；未登录由 Security 链统一 401，不在此处理。
 */
@Aspect
@Component
public class PermissionAspect {

    private final AdminContextCacheManager adminContextCache;

    public PermissionAspect(AdminContextCacheManager adminContextCache) {
        this.adminContextCache = adminContextCache;
    }

    /**
     * 校验 @RequirePermission 声明的权限码（经 AdminContextCacheManager 缓存读取）。
     *
     * @param requirePermission 方法上的权限注解（如 user:create）
     * @throws BaseException 未登录 401 code=10001；无权限 403 code=40001
     */
    @Before("@annotation(requirePermission)")
    public void checkPermission(RequirePermission requirePermission) {
        AuthUser user = UserContext.get();
        if (user == null) {
            throw new NotLoginException(AuthMessageConstant.NOT_LOGIN);
        }
        boolean hasPermission = adminContextCache.get(user.userId())
                .permissionCodes().contains(requirePermission.value());
        if (!hasPermission) {
            throw new NoPermissionException(AuthMessageConstant.NO_PERMISSION);
        }
    }
}
