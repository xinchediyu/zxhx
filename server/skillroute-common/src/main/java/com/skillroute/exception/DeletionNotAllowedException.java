package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 引用约束禁删异常（30004，409）
 */
public class DeletionNotAllowedException extends BaseException {

    public DeletionNotAllowedException() {
        super(ErrorCode.REFERENCE_CONSTRAINT, HttpStatus.CONFLICT, "存在引用，禁止删除");
    }

    public DeletionNotAllowedException(String msg) {
        super(ErrorCode.REFERENCE_CONSTRAINT, HttpStatus.CONFLICT, msg);
    }

    public DeletionNotAllowedException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.REFERENCE_CONSTRAINT, HttpStatus.CONFLICT, msg, fieldErrors);
    }
}
