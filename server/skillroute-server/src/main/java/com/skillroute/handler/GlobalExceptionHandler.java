package com.skillroute.handler;

import com.skillroute.constant.ErrorCode;
import com.skillroute.result.R;
import com.skillroute.exception.BaseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/**
 * 全局异常 → 统一响应（04 §2.1/2.2：真实 HTTP 状态码 + 稳定业务码，不泄露内部细节）。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常（04 附录 A 各码自带状态码；携带 fieldErrors 时逐字段返回）——场景化子类统一走基类分派 */
    @ExceptionHandler(BaseException.class)
    public ResponseEntity<R<Void>> handleBiz(BaseException ex) {
        R<Void> body = ex.getFieldErrors() != null
                ? R.fail(ex.getCode(), ex.getMessage(), ex.getFieldErrors())
                : R.fail(ex.getCode(), ex.getMessage());
        return ResponseEntity.status(ex.getHttpStatus()).body(body);
    }

    /** 参数校验失败：400 / 20001 + fieldErrors 逐字段原因（04 §2.4-3） */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<R<Void>> handleValidation(MethodArgumentNotValidException ex) {
        List<R.FieldErrorItem> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();
        return ResponseEntity.badRequest()
                .body(R.fail(ErrorCode.VALIDATION_ERROR, "参数校验失败", fieldErrors));
    }

    /** 请求体不可解析（JSON 格式错误/类型不符）：400 / 20001 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<R<Void>> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(R.fail(ErrorCode.VALIDATION_ERROR, "请求体格式错误"));
    }

    /** 路径参数类型不匹配（如 {id} 传非数字）：400 / 20001 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<R<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        R.FieldErrorItem item = new R.FieldErrorItem(ex.getName(), "参数格式不正确");
        return ResponseEntity.badRequest()
                .body(R.fail(ErrorCode.VALIDATION_ERROR, "参数校验失败", List.of(item)));
    }

    /** 查询对象字段绑定失败（如 status 传未知状态编码）：400 / 20001 + 逐字段原因 */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<R<Void>> handleBind(BindException ex) {
        List<R.FieldErrorItem> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();
        return ResponseEntity.badRequest()
                .body(R.fail(ErrorCode.VALIDATION_ERROR, "参数校验失败", fieldErrors));
    }

    /** 资源不存在：404 / 30001（04 §2.2） */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<R<Void>> handleNoResource(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(R.fail(ErrorCode.NOT_FOUND, "资源不存在或不可见"));
    }

    /** HTTP 方法不支持：405（语义正确即可，无业务码段） */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<R<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(R.fail(ErrorCode.VALIDATION_ERROR, "请求方法不支持"));
    }

    /** 上传超出容器大小限制（>3MB）：400 / 20002 指向 file（契约 C-A1-06：大小不符 20002，不能落 500） */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<R<Void>> handleMaxUpload(MaxUploadSizeExceededException ex) {
        R.FieldErrorItem item = new R.FieldErrorItem("file", "文件大小超出限制");
        return ResponseEntity.badRequest()
                .body(R.fail(ErrorCode.FILE_INVALID, "文件大小超出限制", List.of(item)));
    }

    /** 兜底：500 / 50001，记录日志但不外泄细节（api-rules 5.3） */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<R<Void>> handleUnknown(Exception ex) {
        log.error("系统内部错误", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(R.fail(ErrorCode.SYSTEM_ERROR, "系统内部错误，请稍后再试"));
    }

    private R.FieldErrorItem toFieldError(FieldError fe) {
        return new R.FieldErrorItem(fe.getField(), fe.getDefaultMessage());
    }
}
