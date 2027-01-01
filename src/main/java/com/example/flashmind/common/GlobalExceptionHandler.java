package com.example.flashmind.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

/** 将控制器抛出的异常转换为统一响应，未预料的异常只在服务端记录详细原因。 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Void>> biz(BizException e) {
        return build(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> valid(MethodArgumentNotValidException e) {
        return build(400, firstMessage(e.getBindingResult()));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<Result<Void>> bind(BindException e) {
        return build(400, firstMessage(e.getBindingResult()));
    }

    private static String firstMessage(org.springframework.validation.BindingResult result) {
        return result.getFieldErrors().stream()
                .findFirst().map(f -> f.getField() + " " + f.getDefaultMessage()).orElse("参数校验失败");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> badJson(HttpMessageNotReadableException e) {
        return build(400, "请求体格式错误");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Result<Void>> status(ResponseStatusException e) {
        return build(e.getStatusCode().value(), e.getReason() == null ? "请求失败" : e.getReason());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<Void>> upload(MaxUploadSizeExceededException e) {
        return build(400, "文件大小超出限制");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> unknown(Exception e) {
        log.error("未处理异常", e);
        return build(500, "服务器内部错误");
    }

    /** 统一让 HTTP 状态码与业务码保持一致，避免 401/500 被包成 HTTP 200。 */
    private ResponseEntity<Result<Void>> build(int code, String message) {
        HttpStatus status = HttpStatus.resolve(code);
        return ResponseEntity.status(status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status)
                .body(Result.fail(code, message));
    }
}