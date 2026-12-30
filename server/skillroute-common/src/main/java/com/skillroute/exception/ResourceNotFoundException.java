package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 资源不存在/不可见异常（30001，404）
 */
public class ResourceNotFoundException extends BaseException {

    public ResourceNotFoundException() {
        super(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "资源不存在或不可见");
    }

    public ResourceNotFoundException(String msg) {
        super(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, msg);
    }

    public ResourceNotFoundException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, msg, fieldErrors);
    }
}
