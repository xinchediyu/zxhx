package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 状态流转不允许异常（30002，409）
 */
public class StateNotAllowedException extends BaseException {

    public StateNotAllowedException() {
        super(ErrorCode.STATE_NOT_ALLOWED, HttpStatus.CONFLICT, "当前状态不允许该操作");
    }

    public StateNotAllowedException(String msg) {
        super(ErrorCode.STATE_NOT_ALLOWED, HttpStatus.CONFLICT, msg);
    }

    public StateNotAllowedException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.STATE_NOT_ALLOWED, HttpStatus.CONFLICT, msg, fieldErrors);
    }
}
