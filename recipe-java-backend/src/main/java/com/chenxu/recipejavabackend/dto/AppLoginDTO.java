package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * C 端小程序登录/注册请求体
 * <p>
 * 对应接口 POST /api/app/auth/login
 * 后端执行"有则登录，无则注册"的自动化逻辑
 *
 * @author chenxu
 */
@Data
@Schema(name = "AppLoginDTO", description = "C端小程序手机号+验证码登录请求参数")
public class AppLoginDTO {

    /**
     * 手机号（与发送验证码时一致）
     */
    @Schema(description = "手机号", example = "13800138000", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /**
     * 6 位数字验证码
     */
    @Schema(description = "6位数字验证码", example = "123456", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "验证码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "验证码格式不正确，需为6位数字")
    private String code;
}
