package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 幂等冲突异常（30009，409）
 */
public class IdempotencyConflictException extends BaseException {

    public IdempotencyConflictException() {
        super(ErrorCode.IDEMPOTENCY_CONFLICT, HttpStatus.CONFLICT, "请求重复，请勿重复提交");
    }

    public IdempotencyConflictException(String msg) {
        super(ErrorCode.IDEMPOTENCY_CONFLICT, HttpStatus.CONFLICT, msg);
    }

    public IdempotencyConflictException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.IDEMPOTENCY_CONFLICT, HttpStatus.CONFLICT, msg, fieldErrors);
    }
}
