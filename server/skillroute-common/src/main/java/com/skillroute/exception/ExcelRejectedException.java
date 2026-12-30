package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * Excel 整份拒绝异常（20003，400）
 */
public class ExcelRejectedException extends BaseException {

    public ExcelRejectedException() {
        super(ErrorCode.EXCEL_REJECTED, HttpStatus.BAD_REQUEST, "文件校验失败，整份拒绝");
    }

    public ExcelRejectedException(String msg) {
        super(ErrorCode.EXCEL_REJECTED, HttpStatus.BAD_REQUEST, msg);
    }

    public ExcelRejectedException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.EXCEL_REJECTED, HttpStatus.BAD_REQUEST, msg, fieldErrors);
    }
}
