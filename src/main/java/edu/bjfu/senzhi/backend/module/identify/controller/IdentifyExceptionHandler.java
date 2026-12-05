package edu.bjfu.senzhi.backend.module.identify.controller;

import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import javax.validation.ConstraintViolationException;

/**
 * M4 模块局部异常处理。
 *
 * <p>只作用于 identify / sample 两个包下的 Controller，避免与 M1 后续的全局
 * {@code @ControllerAdvice} 抢占；用 LOWEST_PRECEDENCE 保证全局处理器优先。</p>
 */
@RestControllerAdvice(basePackages = {
        "edu.bjfu.senzhi.backend.module.identify",
        "edu.bjfu.senzhi.backend.module.sample"})
@Order(Ordered.LOWEST_PRECEDENCE)
public class IdentifyExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(IdentifyExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public Result<Void> handleBiz(BizException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<Void> handleValidation(BindException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String message = fieldError == null ? "请求参数校验失败" : fieldError.getDefaultMessage();
        return Result.fail(ErrorCode.BAD_REQUEST.getCode(), message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraint(ConstraintViolationException e) {
        return Result.fail(ErrorCode.BAD_REQUEST.getCode(), e.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    public Result<Void> handleBadRequest(Exception e) {
        log.warn("M4 请求参数解析失败：{}", e.getMessage());
        return Result.fail(ErrorCode.BAD_REQUEST.getCode(), "请求参数格式不正确");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleUnexpected(Exception e) {
        log.error("M4 接口未预期异常：{}", e.getMessage(), e);
        return Result.fail(ErrorCode.INTERNAL_ERROR.getCode(), "服务器内部错误，请稍后重试");
    }
}
