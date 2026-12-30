package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 唯一键冲突异常（30003，409）
 */
public class DuplicateException extends BaseException {

    public DuplicateException() {
        super(ErrorCode.DUPLICATE, HttpStatus.CONFLICT, "数据已存在");
    }

    public DuplicateException(String msg) {
        super(ErrorCode.DUPLICATE, HttpStatus.CONFLICT, msg);
    }

    public DuplicateException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.DUPLICATE, HttpStatus.CONFLICT, msg, fieldErrors);
    }
}
