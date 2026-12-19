package com.skillroute.service;

import com.skillroute.domain.vo.AdminLoginVo;
import com.skillroute.domain.dto.LoginDto;
import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.LoginDto;
import com.skillroute.domain.vo.AdminLoginVo;
import com.skillroute.domain.vo.AdminMeVo;

/**
 * B12 系统认证服务（B-B12-01~04，04 §4.11）。
 * 实现见 service/impl/AdminAuthServiceImpl。
 */
public interface AdminAuthService {

    /** B-B12-01 后台登录（频控 → 锁定 → 凭据 → 签发） */
    AdminLoginVo login(LoginDto request, String ip);

    /** B-B12-02 后台登出 */
    void logout(AuthUser user);

    /** B-B12-04 修改本人密码（清除首登改密标记，会话保持） */
    void changePassword(AuthUser authUser, String oldPassword, String newPassword);

    /** B-B12-03 当前用户与权限（roles + 菜单树 + 按钮权限码） */
    AdminMeVo me(AuthUser authUser);
}
