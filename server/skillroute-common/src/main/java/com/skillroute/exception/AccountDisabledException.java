package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 账号停用异常（10005，403）
 */
public class AccountDisabledException extends BaseException {

    public AccountDisabledException() {
        super(ErrorCode.ACCOUNT_DISABLED, HttpStatus.FORBIDDEN, "账号已停用");
    }

    public AccountDisabledException(String msg) {
        super(ErrorCode.ACCOUNT_DISABLED, HttpStatus.FORBIDDEN, msg);
    }

    public AccountDisabledException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.ACCOUNT_DISABLED, HttpStatus.FORBIDDEN, msg, fieldErrors);
    }
}
