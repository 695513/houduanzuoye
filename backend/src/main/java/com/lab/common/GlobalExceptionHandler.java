package com.lab.common;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 全局异常处理：任何异常都转成统一 Result，绝不把 Java 堆栈返回给前端。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusiness(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        log.warn("业务异常 code={} msg={}", code.getCode(), e.getMessage());
        return ResponseEntity.status(code.getHttpStatus()).body(Result.fail(code, e.getMessage()));
    }

    /** @Valid 校验失败：返回字段级错误 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidation(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(this::formatFieldError)
                .collect(Collectors.joining("；"));
        return build(ErrorCode.PARAM_ERROR, detail);
    }

    /** 方法参数上的约束校验失败 */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraint(ConstraintViolationException e) {
        String detail = e.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + " " + v.getMessage())
                .collect(Collectors.joining("；"));
        return build(ErrorCode.PARAM_ERROR, detail);
    }

    /** 方法级权限校验失败（@PreAuthorize） */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Result<Void>> handleAccessDenied(AccessDeniedException e) {
        return build(ErrorCode.FORBIDDEN, "没有操作权限");
    }

    /** 认证失败 */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Result<Void>> handleAuth(AuthenticationException e) {
        return build(ErrorCode.UNAUTHORIZED, "未登录或登录已失效");
    }

    /** 兜底：只记日志，向前端返回通用文案 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleUnexpected(Exception e) {
        log.error("未处理异常", e);
        return build(ErrorCode.SERVER_ERROR, "服务器内部错误，请联系管理员");
    }

    private String formatFieldError(FieldError fe) {
        // 校验注解里的 message 已经写清了字段含义，这里不再拼英文属性名
        return fe.getDefaultMessage();
    }

    private ResponseEntity<Result<Void>> build(ErrorCode code, String message) {
        return ResponseEntity.status(code.getHttpStatus()).body(Result.fail(code, message));
    }
}
