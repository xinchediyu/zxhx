package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 原密码错误异常（10007，400）
 */
public class OldPasswordException extends BaseException {

    public OldPasswordException() {
        super(ErrorCode.OLD_PASSWORD_ERROR, HttpStatus.BAD_REQUEST, "原密码错误");
    }

    public OldPasswordException(String msg) {
        super(ErrorCode.OLD_PASSWORD_ERROR, HttpStatus.BAD_REQUEST, msg);
    }

    public OldPasswordException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.OLD_PASSWORD_ERROR, HttpStatus.BAD_REQUEST, msg, fieldErrors);
    }
}
