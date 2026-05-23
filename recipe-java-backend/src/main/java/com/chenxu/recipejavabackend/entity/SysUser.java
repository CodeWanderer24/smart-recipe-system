package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户账号主表
 * 定位：仅用于系统登录、鉴权和基础账号管理
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_user")
@Schema(name = "SysUser", description = "用户账号主表")
public class SysUser implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户唯一ID（雪花算法）
     */
    @Schema(description = "用户唯一ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 手机号（登录账号），唯一
     */
    @Schema(description = "手机号（登录账号）")
    @TableField("phone")
    private String phone;

    /**
     * 登录密码（BCrypt加密存储，绝不明文）
     */
    @Schema(description = "登录密码（BCrypt加密）", accessMode = Schema.AccessMode.WRITE_ONLY)
    @TableField("password")
    private String password;

    /**
     * 昵称（微信昵称或系统昵称）
     */
    @Schema(description = "用户昵称")
    @TableField("nickname")
    private String nickname;

    /**
     * 账号状态：1=正常，0=封禁
     */
    @Schema(description = "账号状态（1:正常, 0:封禁）")
    @TableField("status")
    private Integer status;

    /**
     * 注册时间（自动填充）
     */
    @Schema(description = "注册时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 最后修改时间（自动填充）
     */
    @Schema(description = "最后修改时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
