package com.skillroute.constant;

/**
 * 业务错误码（04 附录 A 总表，实现期新增须先入表再编码）。
 * 五位分段：1xxxx 认证会话 / 2xxxx 参数校验 / 3xxxx 业务规则 / 4xxxx 权限 / 5xxxx 系统第三方。
 */
public interface ErrorCode {

    // ---- 1xxxx 认证会话 ----
    int NOT_LOGIN = 10001;
    int TOKEN_INVALID = 10002;
    int CREDENTIALS_ERROR = 10003;
    int ACCOUNT_LOCKED = 10004;
    int ACCOUNT_DISABLED = 10005;
    int VERIFY_CODE_INVALID = 10006;
    int OLD_PASSWORD_ERROR = 10007;

    // ---- 2xxxx 参数校验 ----
    int VALIDATION_ERROR = 20001;
    int FILE_INVALID = 20002;
    int EXCEL_REJECTED = 20003;

    // ---- 3xxxx 业务规则 ----
    int NOT_FOUND = 30001;
    int STATE_NOT_ALLOWED = 30002;
    int DUPLICATE = 30003;
    int REFERENCE_CONSTRAINT = 30004;
    int QUOTA_EXHAUSTED = 30005;
    int TOO_FREQUENT = 30006;
    int QUESTION_POOL_EMPTY = 30007;
    int IDEMPOTENCY_CONFLICT = 30009;
    int AI_DISABLED = 30010;
    int AI_REJECTED = 30011;

    // ---- 4xxxx 权限 ----
    int NO_PERMISSION = 40001;
    int DATA_SCOPE_DENIED = 40002;

    // ---- 5xxxx 系统第三方 ----
    int SYSTEM_ERROR = 50001;
    int AGENT_UNAVAILABLE = 50002;
    int AI_FAILED = 50003;
    int THIRD_PARTY_UNAVAILABLE = 50004;
}
