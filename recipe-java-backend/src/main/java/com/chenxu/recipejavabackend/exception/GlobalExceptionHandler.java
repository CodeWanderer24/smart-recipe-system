package com.chenxu.recipejavabackend.exception;

import cn.dev33.satoken.exception.NotLoginException;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 全局异常处理器
 * <p>
 * 使用 {@code @RestControllerAdvice} 捕获项目中所有 Controller 层抛出的异常，
 * 统一包装为 {@link Result} 格式返回，避免异常堆栈信息直接暴露给前端。
 * <p>
 * 处理的异常类型：
 * <ul>
 * <li>{@link NotLoginException} - Sa-Token 未登录/Token过期 → HTTP 401</li>
 * <li>{@link MethodArgumentNotValidException} - 请求参数校验失败 → HTTP 400</li>
 * <li>{@link Exception} - 所有未捕获的其他异常（兜底） → HTTP 500</li>
 * </ul>
 *
 * @author chenxu
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理 Sa-Token 未登录/Token 过期异常
     * <p>
     * 当访问需要鉴权的接口时，若 Token 不存在、已过期或已注销，
     * Sa-Token 拦截器会抛出此异常，统一返回 HTTP 401。
     *
     * @param e Sa-Token 抛出的未登录异常
     * @return 业务错误响应 {code: 401, msg: "Token已过期，请重新登录"}
     */
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ExceptionHandler(NotLoginException.class)
    public Result<Void> handleNotLoginException(NotLoginException e) {
        log.warn("[鉴权失败] Token 无效或已过期: {}", e.getMessage());
        return Result.fail(401, "Token已过期，请重新登录");
    }

    /**
     * 处理自定义业务异常（密码错误、手机号已存在等可预期的业务规则冲突）
     * <p>
     * Service 层主动抛出 {@link BusinessException}，此处统一捕获并返回 HTTP 400。
     *
     * @param e 自定义业务异常
     * @return 业务错误响应 {code: 400, msg: "来自 Service 的错误描述"}
     */
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        log.warn("[业务异常] {}", e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }

    /**
     * 处理 Bean Validation 参数校验失败异常
     * <p>
     * 当 {@code @Valid} 注解的入参未通过校验（如手机号为空、格式不正确），
     * Spring 会抛出此异常，将所有校验错误信息拼接后返回给前端。
     *
     * @param e 参数校验异常
     * @return 业务错误响应 {code: 400, msg: "校验错误信息"}
     */
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidationException(MethodArgumentNotValidException e) {
        BindingResult bindingResult = e.getBindingResult();
        List<FieldError> fieldErrors = bindingResult.getFieldErrors();
        // 将所有字段错误信息拼接，如："手机号不能为空; 密码不能为空"
        String errorMsg = fieldErrors.stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("[参数校验失败] {}", errorMsg);
        return Result.fail(400, errorMsg);
    }

    /**
     * 处理静态资源未找到异常（如 favicon.ico）
     * <p>
     * Spring Boot 3 默认对未找到的静态资源抛出此异常。
     * 我们将其捕获并返回 404，但不记录 ERROR 日志，避免控制台被 favicon.ico 报错淹没。
     *
     * @param e 资源未找到异常
     * @return 业务错误响应 {code: 404, msg: "资源不存在"}
     */
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNoResourceFoundException(NoResourceFoundException e) {
        log.warn("[资源不存在] 路径: {}", e.getResourcePath());
        return Result.fail(404, "资源不存在");
    }

    /**
     * 兜底异常处理器 - 捕获所有未被上方处理器覆盖的运行时异常
     * <p>
     * 记录完整堆栈信息到日志（方便排查），但返回给前端的是通用错误信息，
     * 避免内部实现细节泄露。
     *
     * @param e 任意未被捕获的异常
     * @return 业务错误响应 {code: 500, msg: "服务器内部错误，请稍后重试"}
     */
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("[服务器内部错误] {}", e.getMessage(), e);
        return Result.fail(500, "服务器内部错误，请稍后重试");
    }
}
