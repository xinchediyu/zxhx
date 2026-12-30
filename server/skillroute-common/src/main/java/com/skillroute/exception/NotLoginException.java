package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 未登录异常（10001，401）
 */
public class NotLoginException extends BaseException {

    public NotLoginException() {
        super(ErrorCode.NOT_LOGIN, HttpStatus.UNAUTHORIZED, "未登录");
    }

    public NotLoginException(String msg) {
        super(ErrorCode.NOT_LOGIN, HttpStatus.UNAUTHORIZED, msg);
    }

    public NotLoginException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.NOT_LOGIN, HttpStatus.UNAUTHORIZED, msg, fieldErrors);
    }
}
