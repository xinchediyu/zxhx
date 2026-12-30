package com.skillroute.service.impl;

import com.skillroute.enums.ExecStatus;
import com.skillroute.service.OperLogService;
import com.skillroute.utils.ClientIp;
import com.skillroute.domain.entity.SysOperLog;
import com.skillroute.mapper.SysOperLogMapper;
import com.skillroute.context.AuthUser;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 操作日志写入（Q4 拍板：本批 B12 写操作统一落 sys_oper_log；查询/导出接口随日志批）。
 * 参数摘要由调用方组装（敏感字段如密码不入参）；写日志失败不影响主流程。
 */
@Service
@RequiredArgsConstructor
public class OperLogServiceImpl implements OperLogService {

    private static final Logger log = LoggerFactory.getLogger(OperLogServiceImpl.class);

    private final SysOperLogMapper sysOperLogMapper;

    /** 成功留痕 */
    public void success(String module, String action, String params, AuthUser operator) {
        write(module, action, params, operator, ExecStatus.SUCCESS, null);
    }

    /** 失败留痕 */
    public void failure(String module, String action, String params, AuthUser operator, String errorMsg) {
        write(module, action, params, operator, ExecStatus.FAILURE, errorMsg);
    }

    private void write(String module, String action, String params, AuthUser operator,
                       ExecStatus execStatus, String errorMsg) {
        try {
            SysOperLog entry = new SysOperLog();
            entry.setModule(module);
            entry.setAction(action);
            entry.setRequestParams(params);
            entry.setOperatorType(operator == null ? "system" : "admin");
            entry.setOperatorId(operator == null ? null : operator.userId());
            entry.setOperatorName(operator == null ? null : operator.username());
            entry.setExecStatus(execStatus);
            entry.setErrorMsg(errorMsg);

            RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
            if (attributes instanceof org.springframework.web.context.request.ServletRequestAttributes servletAttrs) {
                HttpServletRequest request = servletAttrs.getRequest();
                entry.setMethod(request.getMethod());
                entry.setUrl(request.getRequestURI());
                entry.setIp(ClientIp.resolve(request));
            }
            sysOperLogMapper.insert(entry);
        } catch (Exception e) {
            log.warn("操作日志写入失败 module={} action={}", module, action, e);
        }
    }
}
