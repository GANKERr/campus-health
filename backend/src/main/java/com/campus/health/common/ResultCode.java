package com.campus.health.common;

/**
 * 业务状态码定义
 */
public enum ResultCode {

    SUCCESS(200, "success"),
    ERROR(500, "服务器内部错误"),
    METHOD_NOT_ALLOWED(405, "请求方法不被支持"),
    PARAM_ERROR(40001, "参数校验失败"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    ACCOUNT_EXISTS(40002, "该学号/工号已存在"),
    PHONE_EXISTS(40003, "该手机号已注册"),
    LOGIN_ERROR(40004, "账号或密码不正确"),
    ACCOUNT_LOCKED(40005, "账号已被锁定，请30分钟后再试"),
    ACCOUNT_DISABLED(40006, "账号已被禁用，请联系管理员"),
    PASSWORD_WEAK(40007, "密码强度不足，需8-20位且含大小写字母和数字"),
    DATA_ERROR(40008, "数据不合法"),
    RECORD_EXISTS(40009, "该记录已存在"),
    PROFILE_REQUIRED(40010, "请先完善个人健康档案"),
    NO_DATA(40011, "暂无数据");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
