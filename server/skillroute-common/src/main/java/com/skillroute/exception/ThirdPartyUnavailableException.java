package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 第三方服务不可用异常（50004，503）
 */
public class ThirdPartyUnavailableException extends BaseException {

    public ThirdPartyUnavailableException() {
        super(ErrorCode.THIRD_PARTY_UNAVAILABLE, HttpStatus.SERVICE_UNAVAILABLE, "第三方服务不可用，请稍后重试");
    }

    public ThirdPartyUnavailableException(String msg) {
        super(ErrorCode.THIRD_PARTY_UNAVAILABLE, HttpStatus.SERVICE_UNAVAILABLE, msg);
    }

    public ThirdPartyUnavailableException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.THIRD_PARTY_UNAVAILABLE, HttpStatus.SERVICE_UNAVAILABLE, msg, fieldErrors);
    }
}
