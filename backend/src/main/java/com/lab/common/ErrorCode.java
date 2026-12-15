package com.lab.common;

import lombok.Getter;

/**
 * 业务错误码。HTTP 状态码与 code 分离：前端看 code，运维看 HTTP。
 */
@Getter
public enum ErrorCode {

    SUCCESS(0, 200, "success"),
    PARAM_ERROR(1001, 400, "参数校验失败"),
    BUSINESS_ERROR(1002, 400, "业务规则不满足"),
    NOT_FOUND(1003, 404, "资源不存在"),
    CONFLICT(1004, 409, "数据已存在"),
    METHOD_NOT_ALLOWED(1005, 405, "请求方法不支持"),
    RATE_LIMITED(1006, 429, "请求过于频繁，请稍后再试"),
    UNAUTHORIZED(1401, 401, "未登录或登录已失效"),
    FORBIDDEN(1403, 403, "没有操作权限"),
    SERVER_ERROR(1500, 500, "服务器内部错误");

    private final int code;
    private final int httpStatus;
    private final String message;

    ErrorCode(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }
}
