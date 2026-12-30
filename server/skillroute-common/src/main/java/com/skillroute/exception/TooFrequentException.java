package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 操作过频异常（30006，429）
 */
public class TooFrequentException extends BaseException {

    public TooFrequentException() {
        super(ErrorCode.TOO_FREQUENT, HttpStatus.TOO_MANY_REQUESTS, "操作过于频繁，请稍后再试");
    }

    public TooFrequentException(String msg) {
        super(ErrorCode.TOO_FREQUENT, HttpStatus.TOO_MANY_REQUESTS, msg);
    }

    public TooFrequentException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.TOO_FREQUENT, HttpStatus.TOO_MANY_REQUESTS, msg, fieldErrors);
    }
}
