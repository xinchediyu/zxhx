package com.skillroute.common;

import org.springframework.http.HttpStatus;

/**
 * 业务异常：携带业务错误码 + 真实 HTTP 状态码（04 §2.1：HTTP 与 code 不得矛盾）。
 */
public class BizException extends RuntimeException {

    private final int code;
    private final HttpStatus httpStatus;

    public BizException(int code, HttpStatus httpStatus, String message) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
