package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 发送验证码请求体
 * <p>
 * 对应 C 端接口 POST /api/app/auth/code
 *
 * @author chenxu
 */
@Data
@Schema(name = "SendCodeDTO", description = "发送验证码请求参数")
public class SendCodeDTO {

    /**
     * 目标手机号（11位国内号码格式）
     */
    @Schema(description = "手机号", example = "13800138000", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
