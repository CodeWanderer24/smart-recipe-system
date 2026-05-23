package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * C 端登录成功响应视图对象
 * <p>
 * 登录/注册成功后返回给小程序前端的数据结构，
 * 包含 Sa-Token 会话 Token 和脱敏的用户基础信息。
 *
 * @author chenxu
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AppLoginVO", description = "C端登录成功响应（Token + 用户信息）")
public class AppLoginVO {

    /**
     * Sa-Token 颁发的会话 Token，前端需持久化并在后续请求头中携带
     * Header 格式：satoken: {token 值} 或 Authorization: Bearer {token 值}
     */
    @Schema(description = "会话 Token（需持久化到本地存储）")
    private String token;

    /**
     * Sa-Token Token 键名（前端设置请求头时的 Key，默认 satoken）
     */
    @Schema(description = "Token 键名（请求头字段名）", example = "satoken")
    private String tokenName;

    /**
     * 用户 ID（雪花算法，Long 类型，因 JS Number 精度问题，序列化为字符串）
     */
    @Schema(description = "用户ID（字符串避免JS精度丢失）")
    private String userId;

    /**
     * 用户昵称
     */
    @Schema(description = "用户昵称", example = "用户8888")
    private String nickname;

    /**
     * 账号状态（1=正常, 0=封禁）
     */
    @Schema(description = "账号状态 1:正常 0:封禁", example = "1")
    private Integer status;

    /**
     * 是否为新注册用户（true 时前端可引导完善信息）
     */
    @Schema(description = "是否为新注册用户", example = "false")
    private Boolean isNewUser;
}
