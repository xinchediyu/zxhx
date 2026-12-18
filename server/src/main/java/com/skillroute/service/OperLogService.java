package com.skillroute.service;

import com.skillroute.security.AuthUser;

/**
 * 操作日志写入服务（Q4 拍板：B12 写操作统一落 sys_oper_log；查询/导出随日志批）。
 * 实现见 service/impl/OperLogServiceImpl。
 */
public interface OperLogService {

    /** 成功留痕 */
    void success(String module, String action, String params, AuthUser operator);

    /** 失败留痕 */
    void failure(String module, String action, String params, AuthUser operator, String errorMsg);
}
