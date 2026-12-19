package edu.t43.exception;

import edu.t43.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class Errors {
    private static final Logger LOG = LoggerFactory.getLogger(Errors.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> business(BusinessException e) {
        return ResponseEntity.status(e.code).body(new Result<>(e.code, e.getMessage(), null));
    }

    @ExceptionHandler({DuplicateKeyException.class, PessimisticLockingFailureException.class})
    public ResponseEntity<Result<Void>> duplicate() {
        return business(new BusinessException(409, "记录已存在或正在处理，请刷新后重试"));
    }

    @ExceptionHandler({ServletRequestBindingException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class, org.springframework.web.bind.MethodArgumentNotValidException.class})
    public ResponseEntity<Result<Void>> badRequest() {
        return business(new BusinessException(400, "请求参数格式不正确"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<Void>> imageSize() {
        return business(new BusinessException(400, "图片不能超过 5 MB"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result<Void>> missing() {
        return business(new BusinessException(404, "地址不存在"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> unexpected(Exception e) {
        LOG.error("请求处理失败，异常类型 {}", e.getClass().getSimpleName());
        return business(new BusinessException(500, "系统错误，请稍后重试"));
    }
}
