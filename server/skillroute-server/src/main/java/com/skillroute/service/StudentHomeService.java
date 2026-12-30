package com.skillroute.service;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.vo.HomeVo;

/**
 * C 端首页聚合服务（C-A2-01，FR-HOME-01~06、FR-AUTH-05，04 §3.2）。
 * 实现见 service/impl/StudentHomeServiceImpl。
 */
public interface StudentHomeService {

    /** C-A2-01 首页聚合（匿名可调；个性化区块登录态才查库，未登录 login_required） */
    HomeVo home(AuthUser user);
}
