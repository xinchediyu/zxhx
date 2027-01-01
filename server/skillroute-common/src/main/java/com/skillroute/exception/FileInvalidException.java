package com.skillroute.exception;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 文件类型/大小不符异常（20002，400，可携带 fieldErrors 指向 file）。
 * 头像上传 C-A1-06：JPG/PNG 且 ≤2MB，不符走本异常。
 */
public class FileInvalidException extends BaseException {

    public FileInvalidException(String msg) {
        super(ErrorCode.FILE_INVALID, HttpStatus.BAD_REQUEST, msg);
    }

    public FileInvalidException(String msg, List<R.FieldErrorItem> fieldErrors) {
        super(ErrorCode.FILE_INVALID, HttpStatus.BAD_REQUEST, msg, fieldErrors);
    }
}
