package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 无权限异常（40001，403）
 */
public class NoPermissionException extends BaseException {

    public NoPermissionException() {
        super(ErrorCode.NO_PERMISSION, HttpStatus.FORBIDDEN, "无操作权限");
    }

    public NoPermissionException(String msg) {
        super(ErrorCode.NO_PERMISSION, HttpStatus.FORBIDDEN, msg);
    }

    public NoPermissionException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.NO_PERMISSION, HttpStatus.FORBIDDEN, msg, fieldErrors);
    }
}
