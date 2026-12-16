package com.campus.health.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常 */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /** 参数校验异常 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidException(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldError() == null
                ? "参数校验失败"
                : e.getBindingResult().getFieldError().getDefaultMessage();
        return Result.error(ResultCode.PARAM_ERROR.getCode(), msg);
    }

    /** 未登录异常（由拦截器抛出） */
    @ExceptionHandler(UnauthorizedException.class)
    public Result<Void> handleUnauthorized(UnauthorizedException e) {
        return Result.error(e.getCode(), e.getMessage());
    }

    /**
     * 请求方法不支持（例如对只支持 PUT 的路径发起 GET）。
     * 修复 BUG-001：此前被下面的兜底处理器捕获并返回 code=500，
     * 导致「用错方法」被误报为「服务器内部故障」，排查时易被带偏。
     * 现返回 405 与明确的接口方法提示。
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        String method = e.getMethod() == null ? "" : e.getMethod();
        log.warn("请求方法不支持: method={}, supported={}", method, e.getSupportedHttpMethods());
        return Result.error(ResultCode.METHOD_NOT_ALLOWED.getCode(),
                "请求方法 " + method + " 不被支持，请使用该接口声明的 HTTP 方法");
    }

    /**
     * 请求体无法解析（JSON 格式错误、字段类型不匹配，例如体温传字符串 "abc"）。
     * 修复 BUG-002：此前被兜底处理器捕获并返回 code=500 且无任何提示。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败: {}", e.getMessage());
        Throwable cause = e.getMostSpecificCause();
        String detail = cause == null ? "" : cause.getMessage();
        String msg = "请求参数格式不正确";
        if (detail != null && detail.contains("temperature")) {
            msg = "体温需为数字类型，请核实后重新提交";
        } else if (detail != null && (detail.contains("steps") || detail.contains("heartRate"))) {
            msg = "步数与心率需为整数类型，请核实后重新提交";
        } else if (detail != null && detail.contains("sleepHours")) {
            msg = "睡眠时长需为数字类型，请核实后重新提交";
        } else if (detail != null && detail.contains("sbp") || detail != null && detail.contains("dbp")) {
            msg = "血压需为整数类型，请核实后重新提交";
        }
        return Result.error(ResultCode.PARAM_ERROR.getCode(), msg);
    }

    /** 查询参数类型不匹配（例如 dates=abc 无法解析为日期） */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.warn("参数类型不匹配: name={}, value={}", e.getName(), e.getValue());
        return Result.error(ResultCode.PARAM_ERROR.getCode(),
                "参数 " + e.getName() + " 取值格式不正确，请检查后重新提交");
    }

    /**
     * 数据完整性冲突（唯一约束 / 外键 / 非空约束）。
     *
     * 修复 BUG-006：用户快速连点「提交打卡」时，多个请求会同时通过服务层的
     * 「当天唯一性校验」（此刻都还没查到记录），随后同时执行 INSERT，
     * 后到的请求撞上数据库唯一约束 UK_RECORD_USER_DATE(USER_ID, RECORD_DATE)，
     * 抛出 ORA-00001。此��被兜底处理器捕获后返回 code=500「服务器内部错误」，
     * 给用户完全无法理解的提示，只能反复点击直到某一次成功。
     *
     * 现将这类冲突识别为业务性错误：返回 40009「该日期已打卡，请勿重复提交」，
     * 与串行重复提交时的提示完全一致，语义自洽。
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public Result<Void> handleDataIntegrityViolation(DataIntegrityViolationException e) {
        String detail = e.getMostSpecificCause() == null ? "" : e.getMostSpecificCause().getMessage();
        log.warn("数据完整性冲突: {}", detail);
        if (detail != null && (detail.contains("UK_VACCINE_UNIQUE") || detail.contains("UK_VACCINE"))) {
            return Result.error(ResultCode.PARAM_ERROR.getCode(), "该疫苗该剂次已登记，请勿重复添加");
        }
        if (detail != null && detail.contains("UK_EXAM_USER_YEAR")) {
            return Result.error(ResultCode.PARAM_ERROR.getCode(), "该用户本年度体检报告已存在");
        }
        if (detail != null && (detail.contains("UK_RECORD_USER_DATE") || detail.contains("UK_RECORD"))) {
            return Result.error(ResultCode.RECORD_EXISTS.getCode(), "该日期已打卡，请勿重复提交");
        }
        if (detail != null && (detail.contains("UK_T_USER_ACCOUNT") || detail.contains("UK_T_USER"))) {
            return Result.error(ResultCode.ACCOUNT_EXISTS.getCode(), "该学号/工号已存在");
        }
        if (detail != null && detail.contains("UK_T_USER_PHONE")) {
            return Result.error(ResultCode.PHONE_EXISTS.getCode(), "该手机号已注册");
        }
        if (detail != null && detail.contains("PK_T_")) {
            // 主键冲突通常意味着序列与表中数据脱节（常见于历史数据手工导入后未同步序列）
            log.error("主键冲突，请检查序列与实际数据是否一致: {}", detail);
            return Result.error(ResultCode.ERROR.getCode(), "数据写入冲突，请重试");
        }
        // 其余完整性冲突仍按参数错误处理，避免误导性的 500
        return Result.error(ResultCode.PARAM_ERROR.getCode(), "数据重复或不符合约束，请检查后重试");
    }

    /** 兜底异常 */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.error(ResultCode.ERROR);
    }
}
