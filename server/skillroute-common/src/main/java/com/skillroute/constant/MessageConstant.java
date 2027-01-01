package com.skillroute.constant;

/**
 * 通用业务消息（跨业务域共享；2026-12-28 重构：内联文案统一收口）。
 * 各域专属消息见 ContentMessageConstant / BiliMessageConstant / AuthMessageConstant。
 */
public interface MessageConstant {
    String UPLOAD_FAILED = "文件上传失败";
    /** 资源不存在/不可见（30001 统一文案） */
    String RESOURCE_NOT_FOUND = "资源不存在或不可见";
    /** 参数校验失败（20001 统一文案，可配 fieldErrors） */
    String PARAM_INVALID = "参数校验失败";
    /** 二次确认标记缺失的统一字段消息 */
    String CONFIRM_REQUIRED = "须二次确认后执行";
    /** 幂等票据冲突（30009） */
    String IDEMPOTENCY_CONFLICT = "请求票据冲突，请刷新后重试";
    /** 系统内置超级管理员不可停用（B-B12-13 防护，2027-01-01） */
    String SUPER_ROLE_CANNOT_DISABLE = "系统内置超级管理员不可停用";
}
