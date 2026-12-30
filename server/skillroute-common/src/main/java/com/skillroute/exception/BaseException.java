package com.skillroute.exception;

import com.skillroute.result.R;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 业务异常基类（2026-12-28 重构：场景化异常层级根，参考 BaseException+子类结构）。
 * 携带业务错误码 + 真实 HTTP 状态码（04 §2.1：HTTP 与 code 不得矛盾）；
 * fieldErrors 仅参数类业务错误使用（04 §2.4）。子类构造内固定自身 code/httpStatus。
 */
@Getter
public abstract class BaseException extends RuntimeException {

    private final int code;
    private final HttpStatus httpStatus;
    private final List<R.FieldErrorItem> fieldErrors;

    protected BaseException(int code, HttpStatus httpStatus, String message) {
        this(code, httpStatus, message, null);
    }

    protected BaseException(int code, HttpStatus httpStatus, String message,
                            List<R.FieldErrorItem> fieldErrors) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
        this.fieldErrors = fieldErrors;
    }
}
