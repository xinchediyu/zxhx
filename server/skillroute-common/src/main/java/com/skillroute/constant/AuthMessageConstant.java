package com.skillroute.constant;

/**
 * 认证与后台账号域业务消息（登录/用户/角色/菜单/权限/频控，2026-12-28 重构收口）。
 * 动态消息为 %d 模板，调用处 String.format 填充。
 */
public interface AuthMessageConstant {

    // ---- 登录与会话（1xxxx） ----
    String CREDENTIALS_ERROR = "账号或密码错误";
    String ACCOUNT_DISABLED = "账号已禁用";
    String ACCOUNT_LOCKED = "账号已锁定，请 %d 分钟后重试";
    String TOKEN_INVALID = "token 无效或已过期";
    String OLD_PASSWORD_ERROR = "原密码错误";
    String NOT_LOGIN = "未登录";
    String NO_PERMISSION = "无接口权限";
    String TOO_FREQUENT = "操作过于频繁，请稍后再试";

    // ---- 学员注册 ----
    String AGREED_REQUIRED = "须阅读并同意用户协议";
    String USERNAME_TAKEN = "用户名已被占用";
    String EMAIL_TAKEN = "邮箱已被占用";

    // ---- 后台用户/角色/菜单 ----
    String DELETE_SELF_FORBIDDEN = "不允许删除自己的账号";
    String DELETE_SUPER_ADMIN_FORBIDDEN = "不允许删除超级管理员账号";
    String USER_NOT_DELETED_STATE = "该用户未处于删除状态";
    String ROLE_CODE_EXISTS = "角色编码已被占用";
    String PERMISSION_CODE_EXISTS = "权限码已被占用";
    String ROLE_IDS_REQUIRED = "至少指定一个角色";
    String ROLE_NOT_FOUND = "角色不存在";
    String MENU_IDS_EMPTY = "菜单 ID 列表不能为空";
    String MENU_NOT_FOUND = "菜单不存在";
    String PARENT_ID_REQUIRED = "父级 ID 不能为空";
    String PARENT_MENU_NOT_FOUND = "父级菜单不存在";
    String PARENT_MENU_INVALID = "父级菜单不能指向自身或其子孙";
    String CHILD_MENU_EXISTS = "存在子级菜单，无法删除";

    // ---- 参数校验 fieldErrors（400 20001） ----
    String FIELD_CONFIRM_REQUIRED = "须二次确认后执行";
    String FIELD_OLD_PASSWORD = "原密码错误";
    String FIELD_ROLE_IDS_REQUIRED = "至少指定一个角色";
    String FIELD_ROLE_NOT_FOUND = "角色不存在";
    String FIELD_MENU_IDS_EMPTY = "菜单 ID 列表不能为空";
    String FIELD_MENU_NOT_FOUND = "菜单不存在";
    String FIELD_PARENT_ID_REQUIRED = "父级 ID 不能为空";
    String FIELD_PARENT_MENU_NOT_FOUND = "父级菜单不存在";
    String FIELD_PARENT_MENU_INVALID = "父级菜单不能指向自身或其子孙";
}
