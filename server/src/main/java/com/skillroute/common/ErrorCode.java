package com.skillroute.common;

/**
 * 业务错误码（04 附录 A 总表，实现期新增须先入表再编码）。
 * 五位分段：1xxxx 认证会话 / 2xxxx 参数校验 / 3xxxx 业务规则 / 4xxxx 权限 / 5xxxx 系统第三方。
 */
public final class ErrorCode {

    private ErrorCode() {
    }

    // ---- 1xxxx 认证会话 ----
    public static final int NOT_LOGIN = 10001;
    public static final int TOKEN_INVALID = 10002;
    public static final int CREDENTIALS_ERROR = 10003;
    public static final int ACCOUNT_LOCKED = 10004;
    public static final int ACCOUNT_DISABLED = 10005;
    public static final int VERIFY_CODE_INVALID = 10006;
    public static final int OLD_PASSWORD_ERROR = 10007;

    // ---- 2xxxx 参数校验 ----
    public static final int VALIDATION_ERROR = 20001;
    public static final int FILE_INVALID = 20002;
    public static final int EXCEL_REJECTED = 20003;

    // ---- 3xxxx 业务规则 ----
    public static final int NOT_FOUND = 30001;
    public static final int STATE_NOT_ALLOWED = 30002;
    public static final int DUPLICATE = 30003;
    public static final int REFERENCE_CONSTRAINT = 30004;
    public static final int QUOTA_EXHAUSTED = 30005;
    public static final int TOO_FREQUENT = 30006;
    public static final int QUESTION_POOL_EMPTY = 30007;
    public static final int IDEMPOTENCY_CONFLICT = 30009;
    public static final int AI_DISABLED = 30010;
    public static final int AI_REJECTED = 30011;

    // ---- 4xxxx 权限 ----
    public static final int NO_PERMISSION = 40001;
    public static final int DATA_SCOPE_DENIED = 40002;

    // ---- 5xxxx 系统第三方 ----
    public static final int SYSTEM_ERROR = 50001;
    public static final int AGENT_UNAVAILABLE = 50002;
    public static final int AI_FAILED = 50003;
    public static final int THIRD_PARTY_UNAVAILABLE = 50004;
}
