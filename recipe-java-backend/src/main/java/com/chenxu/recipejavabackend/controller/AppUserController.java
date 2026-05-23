package com.chenxu.recipejavabackend.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.service.ISysUserService;
import com.chenxu.recipejavabackend.vo.SysUserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * C端用户管理控制器
 * <p>
 * 安全边界：所有接口从 Sa-Token 取当前用户 ID，只操作"自己的"用户数据。
 *
 * @author chenxu
 */
@RestController
@RequestMapping("/app/user")
@RequiredArgsConstructor
@Tag(name = "C端用户管理", description = "小程序端用户个人信息管理")
public class AppUserController {

    private final ISysUserService sysUserService;

    /**
     * 获取当前登录用户个人信息
     * <p>
     * 从 Token 中自动识别当前用户，返回用户的昵称、脱敏手机号以及账号状态等信息。
     *
     * @return 用户信息（已脱敏）
     */
    @Operation(summary = "获取我的个人信息", description = "Token 鉴权自动识别用户。返回脱敏后的个人信息。")
    @GetMapping("/info")
    public Result<SysUserVO> getMyInfo() {
        Long currentUserId = StpUtil.getLoginIdAsLong();
        return Result.success(sysUserService.getMyInfo(currentUserId));
    }
}
