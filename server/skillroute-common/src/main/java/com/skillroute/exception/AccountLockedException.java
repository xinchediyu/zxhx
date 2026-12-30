package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 账号锁定异常（10004，423）
 */
public class AccountLockedException extends BaseException {

    public AccountLockedException() {
        super(ErrorCode.ACCOUNT_LOCKED, HttpStatus.LOCKED, "账号已锁定");
    }

    public AccountLockedException(String msg) {
        super(ErrorCode.ACCOUNT_LOCKED, HttpStatus.LOCKED, msg);
    }

    public AccountLockedException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.ACCOUNT_LOCKED, HttpStatus.LOCKED, msg, fieldErrors);
    }
}
