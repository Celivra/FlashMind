package com.example.flashmind.common;

/** 统一的 API 响应。成功时业务码为 200，即使创建资源的 HTTP 状态为 201。 */
public record Result<T>(int code, String message, T data) {
    public static <T> Result<T> ok(T data) { return new Result<>(200, "ok", data); }
    public static Result<Void> ok() { return new Result<>(200, "ok", null); }
    public static <T> Result<T> fail(int code, String message) { return new Result<>(code, message, null); }
}
