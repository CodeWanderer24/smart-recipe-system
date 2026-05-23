package com.chenxu.recipejavabackend.controller;

import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.AppLoginDTO;
import com.chenxu.recipejavabackend.dto.SendCodeDTO;
import com.chenxu.recipejavabackend.service.IAppAuthService;
import com.chenxu.recipejavabackend.vo.AppLoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端小程序用户认证控制器
 * <p>
 * 职责：接收前端参数、调用 Service、返回统一结构的 {@link Result}，零业务逻辑。
 * <p>
 * 接口概览：
 * <ul>
 * <li>{@code POST /api/app/auth/code} — 发送手机验证码（演示模式直接返回验证码）</li>
 * <li>{@code POST /api/app/auth/login} — 验证码登录/注册（有则登录，无则自动注册）</li>
 * </ul>
 *
 * @author chenxu
 */
@RestController
@RequestMapping("/app/auth")
@RequiredArgsConstructor
@Tag(name = "C端认证管理", description = "小程序手机号+验证码登录/注册接口")
public class AppAuthController {

    private final IAppAuthService appAuthService;

    /**
     * 发送手机验证码
     * <p>
     * 生成 6 位随机验证码，写入 Redis（key=code:{phone}，TTL=5min）。
     * 毕设演示模式：验证码通过接口直接返回，生产环境需对接真实短信平台。
     *
     * @param dto 包含手机号的请求体
     * @return 验证码字符串（演示模式）
     */
    @PostMapping("/code")
    @Operation(summary = "发送手机验证码", description = "生成6位验证码存入Redis（5分钟有效）。演示模式下验证码直接返回，无需短信平台，方便毕设测试。")
    public Result<String> sendCode(@Valid @RequestBody SendCodeDTO dto) {
        String code = appAuthService.sendCode(dto);
        return Result.success("验证码已发送（演示模式：验证码直接返回）", code);
    }

    /**
     * 手机号+验证码登录/注册（一体化，有则登录，无则注册）
     * <p>
     * 流程：
     * 1. 校验 Redis 验证码 → 2. 删除验证码（防重放）→
     * 3. 查询手机号是否已注册 → 4. 自动注册（如需）→
     * 5. Sa-Token 创建会话 → 6. 返回 Token + 用户信息
     *
     * @param dto 包含手机号和验证码的请求体
     * @return 登录成功信息（Token + 用户信息 + 是否新用户）
     */
    @PostMapping("/login")
    @Operation(summary = "验证码登录/注册", description = "校验验证码后实现「有则登录，无则注册」。登录成功返回 Token 和用户基础信息，isNewUser=true 时前端可引导完善个人档案。")
    public Result<AppLoginVO> login(@Valid @RequestBody AppLoginDTO dto) {
        AppLoginVO vo = appAuthService.login(dto);
        String msg = Boolean.TRUE.equals(vo.getIsNewUser()) ? "注册并登录成功" : "登录成功";
        return Result.success(msg, vo);
    }
}
