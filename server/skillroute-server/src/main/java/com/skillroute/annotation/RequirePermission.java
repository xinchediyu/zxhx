package com.skillroute.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 按钮级 RBAC 权限校验（04 §2.6，X2）：标注在 B 端写操作方法上，
 * 校验当前用户的 permission_codes，缺失 → 403 code=40001。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /** 权限码，如 user:create */
    String value();
}
