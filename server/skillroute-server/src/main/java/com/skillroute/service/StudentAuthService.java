package com.skillroute.service;

import com.skillroute.domain.dto.LoginDto;
import com.skillroute.domain.dto.RegisterDto;
import com.skillroute.domain.vo.StudentLoginVo;
import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.LoginDto;
import com.skillroute.domain.dto.RegisterDto;
import com.skillroute.domain.vo.StudentLoginVo;
import com.skillroute.domain.vo.StudentProfileVo;

/**
 * A1 学员账号与认证服务（C-A1-01/02/03/04/07，04 §3.1）。
 * 实现见 service/impl/StudentAuthServiceImpl。
 */
public interface StudentAuthService {

    /** C-A1-01 注册（频控 → 唯一校验 → 注册即登录，201） */
    StudentLoginVo register(RegisterDto request, String ip);

    /** C-A1-02 登录（频控 → 锁定 → 凭据 → 签发） */
    StudentLoginVo login(LoginDto request, String ip);

    /** C-A1-03 登出（幂等） */
    void logout(AuthUser user);

    /** C-A1-04 当前用户信息（含 stats 计算字段） */
    StudentProfileVo profile(Long studentId);

    /** C-A1-07 修改密码（原密码错 10007，会话保持） */
    void changePassword(Long studentId, String oldPassword, String newPassword);
}
