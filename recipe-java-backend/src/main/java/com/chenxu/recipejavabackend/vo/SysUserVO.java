package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * C端用户展示 VO (已脱敏)
 * <p>
 * 遵循企业级开发规范，绝不向前端返回密码字段，同时对关键隐私信息（手机号）进行脱敏处理。
 *
 * @author chenxu
 */
@Data
@Schema(name = "SysUserVO", description = "C端用户展示对象")
public class SysUserVO {

    @Schema(description = "用户ID")
    private Long id;

    /**
     * 脱敏后的手机号 (e.g. 188****8888)
     */
    @Schema(description = "手机号(脱敏)")
    private String phone;

    @Schema(description = "用户昵称")
    private String nickname;

    @Schema(description = "账号状态：1=正常，0=封禁")
    private Integer status;

    @Schema(description = "注册时间")
    private LocalDateTime createTime;

    /**
     * 辅助脱敏方法
     */
    public void desensitizePhone() {
        if (this.phone != null && this.phone.length() == 11) {
            this.phone = this.phone.replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
        }
    }
}
