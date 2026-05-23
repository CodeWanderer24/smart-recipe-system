package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 登录请求数据传输对象
 * 前端 POST /api/admin/login 时传入此 DTO
 *
 * @author chenxu
 */
@Data
@Schema(name = "LoginDTO", description = "登录请求参数")
public class LoginDTO {

    /**
     * 手机号（登录账号）
     */
    @Schema(description = "手机号（登录账号）", example = "13800000001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /**
     * 登录密码（明文，由后端进行 BCrypt 比对）
     */
    @Schema(description = "登录密码（明文传输，后端 BCrypt 比对）", example = "123456", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    private String password;
}
