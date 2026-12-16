package com.campus.health.common;

/**
 * 未登录/无权限异常
 */
public class UnauthorizedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int code;

    public UnauthorizedException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
