package com.example.flashmind.common;

/** 业务层用状态码和可展示的消息描述失败，未指定状态码时按请求错误处理。 */
public class BizException extends RuntimeException {
    private final int code;
    public BizException(String message) { this(400, message); }
    public BizException(int code, String message) { super(message); this.code = code; }
    public int getCode() { return code; }
}
