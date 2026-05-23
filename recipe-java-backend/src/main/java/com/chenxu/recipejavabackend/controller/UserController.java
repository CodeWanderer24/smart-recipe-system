package com.chenxu.recipejavabackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.SysUserQueryDTO;
import com.chenxu.recipejavabackend.service.ISysUserService;
import com.chenxu.recipejavabackend.vo.SysUserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户管理控制器
 * <p>
 * 提供给 Web 端管理员使用，用于查询和管控 C 端注册用户。
 *
 * @author chenxu
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@Tag(name = "用户管理接口", description = "供Web管理端管控C端用户生命周期")
public class UserController {

    private final ISysUserService sysUserService;

    @Operation(summary = "分页查询C端用户", description = "支持昵称模糊、手机号精确搜索。返回信息中手机号中心4位打码，防泄漏。")
    @GetMapping("/page")
    public Result<IPage<SysUserVO>> pageUsers(SysUserQueryDTO query) {
        return Result.success(sysUserService.pageUsers(query));
    }

    @Operation(summary = "账号状态修改（封禁/解封）", description = "状态：0=封禁，1=正常。操作封禁时，系统会自动将该用户强制踢下线。")
    @Parameter(name = "id", description = "用户唯一ID", required = true)
    @Parameter(name = "status", description = "新状态 (0:封禁, 1:正常)", required = true)
    @PutMapping("/status/{id}/{status}")
    public Result<Void> changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        sysUserService.changeStatus(id, status);
        return Result.success();
    }

    @Operation(summary = "重置密码", description = "管理员强制重置违规或遗忘密码用户的密码为默认值 (123456)，并使其下线。")
    @Parameter(name = "id", description = "用户唯一ID", required = true)
    @PutMapping("/password/{id}/reset")
    public Result<Void> resetPassword(@PathVariable Long id) {
        sysUserService.resetPassword(id);
        return Result.success();
    }
}
