package com.skillroute.exception;

import com.skillroute.domain.entity.R;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 业务异常：携带业务错误码 + 真实 HTTP 状态码（04 §2.1：HTTP 与 code 不得矛盾）。
 * fieldErrors 仅参数类业务错误使用（如 10007 原密码错误指向 old_password，04 C-A1-07）。
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;
    private final HttpStatus httpStatus;
    private final List<R.FieldErrorItem> fieldErrors;

    public BizException(int code, HttpStatus httpStatus, String message) {
        this(code, httpStatus, message, null);
    }

    public BizException(int code, HttpStatus httpStatus, String message,
                        List<R.FieldErrorItem> fieldErrors) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
        this.fieldErrors = fieldErrors;
    }
}
