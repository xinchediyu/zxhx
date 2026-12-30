package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 参数校验异常（20001，400，可携带 fieldErrors）
 */
public class ValidationException extends BaseException {

    public ValidationException() {
        super(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "参数校验失败");
    }

    public ValidationException(String msg) {
        super(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, msg);
    }

    public ValidationException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, msg, fieldErrors);
    }
}
