package com.chenxu.recipejavabackend.exception;

import lombok.Getter;

/**
 * 业务异常类（自定义受检异常）
 * <p>
 * 用于在 Service 层主动抛出可预期的业务错误，如"账号不存在"、"手机号已注册"等。
 * {@link GlobalExceptionHandler} 会捕获此异常并统一返回 HTTP 400。
 * <p>
 * 使用示例：
 * 
 * <pre>
 * throw new BusinessException("该手机号已被注册");
 * throw new BusinessException(400, "账号不存在");
 * </pre>
 *
 * @author chenxu
 */
@Getter
public class BusinessException extends RuntimeException {

    /**
     * 业务错误码（默认 400）
     */
    private final Integer code;

    /**
     * 使用默认 400 错误码构造业务异常
     *
     * @param message 错误描述信息
     */
    public BusinessException(String message) {
        super(message);
        this.code = 400;
    }

    /**
     * 使用自定义错误码构造业务异常
     *
     * @param code    业务错误码
     * @param message 错误描述信息
     */
    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }
}
