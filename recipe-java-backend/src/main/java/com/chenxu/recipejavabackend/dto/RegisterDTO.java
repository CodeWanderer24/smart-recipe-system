package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册请求数据传输对象
 * 前端 POST /api/admin/register 时传入此 DTO
 *
 * @author chenxu
 */
@Data
@Schema(name = "RegisterDTO", description = "用户注册请求参数")
public class RegisterDTO {

    /**
     * 手机号（登录账号，注册时必须唯一）
     */
    @Schema(description = "手机号（注册账号）", example = "13800000001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /**
     * 登录密码（明文，后端进行 BCrypt 加密后存储）
     */
    @Schema(description = "登录密码（6-20位）", example = "123456", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度须在6到20位之间")
    private String password;

    /**
     * 用户昵称（可选，默认为"用户_手机号后四位"）
     */
    @Schema(description = "用户昵称（可选，最多20字）", example = "陈旭")
    @Size(max = 20, message = "昵称最多20个字符")
    private String nickname;
}
