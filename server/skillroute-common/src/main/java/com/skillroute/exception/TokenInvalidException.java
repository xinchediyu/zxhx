package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * Token 无效/失效异常（10002，401）
 */
public class TokenInvalidException extends BaseException {

    public TokenInvalidException() {
        super(ErrorCode.TOKEN_INVALID, HttpStatus.UNAUTHORIZED, "登录状态失效，请重新登录");
    }

    public TokenInvalidException(String msg) {
        super(ErrorCode.TOKEN_INVALID, HttpStatus.UNAUTHORIZED, msg);
    }

    public TokenInvalidException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.TOKEN_INVALID, HttpStatus.UNAUTHORIZED, msg, fieldErrors);
    }
}
