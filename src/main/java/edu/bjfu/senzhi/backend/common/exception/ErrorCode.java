package edu.bjfu.senzhi.backend.common.exception;

public enum ErrorCode {
    SUCCESS(200, "OK"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或会话已过期"),
    FORBIDDEN(403, "无权限执行该操作"),
    NOT_FOUND(404, "目标资源不存在"),
    CONFLICT(409, "业务状态冲突或数据已存在"),
    INTERNAL_ERROR(500, "服务器内部异常");

    private final int code;
    private final String defaultMessage;

    ErrorCode(int code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}