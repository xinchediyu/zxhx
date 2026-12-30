package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 账号或密码错误异常（10003，401）
 */
public class CredentialsException extends BaseException {

    public CredentialsException() {
        super(ErrorCode.CREDENTIALS_ERROR, HttpStatus.UNAUTHORIZED, "用户名或密码错误");
    }

    public CredentialsException(String msg) {
        super(ErrorCode.CREDENTIALS_ERROR, HttpStatus.UNAUTHORIZED, msg);
    }

    public CredentialsException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.CREDENTIALS_ERROR, HttpStatus.UNAUTHORIZED, msg, fieldErrors);
    }
}
