package com.chenxu.recipejavabackend.controller;

import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.LoginDTO;
import com.chenxu.recipejavabackend.dto.RegisterDTO;
import com.chenxu.recipejavabackend.service.ISysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证（鉴权）控制器
 * <p>
 * 严格遵循四层架构：Controller 层只负责接收请求参数和返回结果，
 * 所有业务逻辑（密码校验、BCrypt、Sa-Token 调用）均在 Service 层处理。
 *
 * @author chenxu
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@Tag(name = "认证管理", description = "登录/注册/登出接口")
public class AuthController {

    private final ISysUserService sysUserService;

    /**
     * 用户登录
     *
     * @param dto 登录请求体（手机号 + 明文密码）
     * @return 成功时返回 Token 字符串
     */
    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "通过手机号和密码登录，成功后返回 Sa-Token 会话 Token")
    public Result<String> login(@Valid @RequestBody LoginDTO dto) {
        String token = sysUserService.login(dto);
        return Result.success(token);
    }

    /**
     * 用户注册
     *
     * @param dto 注册请求体（手机号 + 明文密码 + 可选昵称）
     * @return 注册并自动登录后的 Token 字符串
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "手机号注册新账号，注册成功后自动登录并返回 Token")
    public Result<String> register(@Valid @RequestBody RegisterDTO dto) {
        String token = sysUserService.register(dto);
        return Result.success(token);
    }

    /**
     * 退出登录
     *
     * @return 操作结果
     */
    @PostMapping("/logout")
    @Operation(summary = "退出登录", description = "注销当前登录会话，使 Token 立即失效")
    public Result<Void> logout() {
        sysUserService.logout();
        return Result.success();
    }
}
