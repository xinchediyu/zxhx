package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 系统内部错误异常（50001，500）
 */
public class SystemException extends BaseException {

    public SystemException() {
        super(ErrorCode.SYSTEM_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "系统内部错误，请稍后再试");
    }

    public SystemException(String msg) {
        super(ErrorCode.SYSTEM_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, msg);
    }

    public SystemException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.SYSTEM_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, msg, fieldErrors);
    }
}
