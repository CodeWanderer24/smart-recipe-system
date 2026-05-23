package com.chenxu.recipejavabackend.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 全局统一响应包装类
 * <p>
 * 所有 Controller 的返回值统一使用此类包装，保证前端能获得结构一致的响应体。
 * 使用示例：
 * 
 * <pre>
 * return Result.success(tokenValue); // 成功，携带数据
 * return Result.success(); // 成功，无数据
 * return Result.fail(400, "账号不存在"); // 业务失败
 * </pre>
 *
 * @param <T> 响应数据类型（泛型）
 * @author chenxu
 */
@Data
@Schema(name = "Result", description = "统一 API 响应包装类")
public class Result<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务状态码：200=成功，400=业务异常，401=未登录/Token过期，500=服务器错误
     */
    @Schema(description = "业务状态码", example = "200")
    private Integer code;

    /**
     * 响应描述信息
     */
    @Schema(description = "响应描述", example = "success")
    private String msg;

    /**
     * 响应数据正文（泛型，可以是任意类型）
     */
    @Schema(description = "响应数据")
    private T data;

    // =============================
    // 私有构造器，禁止外部 new
    // =============================

    private Result() {
    }

    private Result(Integer code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    // =============================
    // 静态工厂方法（推荐使用）
    // =============================

    /**
     * 操作成功（携带数据）
     *
     * @param data 返回的业务数据
     * @param <T>  数据类型
     * @return Result 对象
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(200, "success", data);
    }

    /**
     * 操作成功（无数据）
     *
     * @return Result 对象
     */
    public static <T> Result<T> success() {
        return new Result<>(200, "success", null);
    }

    /**
     * 操作失败（指定状态码和错误信息）
     *
     * @param code 业务状态码（如 400、401、403、500）
     * @param msg  错误描述
     * @param <T>  数据类型（此时 data 为 null）
     * @return Result 对象
     */
    public static <T> Result<T> fail(Integer code, String msg) {
        return new Result<>(code, msg, null);
    }

    /**
     * 操作成功（自定义描述信息 + 数据）
     *
     * @param msg  自定义描述，如"上传成功"
     * @param data 返回的业务数据
     * @param <T>  数据类型
     * @return Result 对象
     */
    public static <T> Result<T> success(String msg, T data) {
        return new Result<>(200, msg, data);
    }

    /**
     * 操作失败（默认 400 状态码，快捷方法）
     *
     * @param msg 错误描述
     * @param <T> 数据类型
     * @return Result 对象
     */
    public static <T> Result<T> error(String msg) {
        return new Result<>(400, msg, null);
    }
}
