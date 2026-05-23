package com.chenxu.recipejavabackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.chenxu.recipejavabackend.dto.LoginDTO;
import com.chenxu.recipejavabackend.dto.RegisterDTO;
import com.chenxu.recipejavabackend.dto.SysUserQueryDTO;
import com.chenxu.recipejavabackend.entity.SysUser;
import com.chenxu.recipejavabackend.vo.SysUserVO;

/**
 * 用户账号业务层接口
 * <p>
 * 继承 MyBatis-Plus 的 {@link IService}，在获得完整 CRUD 能力的同时，
 * 扩展登录、注册等核心认证业务方法。
 *
 * @author chenxu
 */
public interface ISysUserService extends IService<SysUser> {

    /**
     * 用户登录
     * <p>
     * 验证手机号和密码，登录成功后通过 Sa-Token 签发会话 Token。
     *
     * @param dto 登录请求参数（手机号 + 明文密码）
     * @return Sa-Token 签发的 Token 字符串
     */
    String login(LoginDTO dto);

    /**
     * 用户注册
     * <p>
     * 创建新账号并自动执行登录，省去前端注册后单独调用登录接口的步骤。
     * 密码使用 BCrypt 加密后存储，绝不明文保存。
     *
     * @param dto 注册请求参数（手机号 + 明文密码 + 可选昵称）
     * @return Sa-Token 签发的 Token 字符串
     */
    String register(RegisterDTO dto);

    /**
     * 分页查询 C端用户列表（Web 管理端使用）
     * 
     * @param query 查询条件（昵称模糊，手机号精确）
     * @return 包含脱敏 VO 的分页结果
     */
    IPage<SysUserVO> pageUsers(SysUserQueryDTO query);

    /**
     * 更改账号状态（封禁/解封）
     * <p>
     * 如果新状态为封禁(0)，同时调用 Sa-Token 强制踢该用户下线。
     * 
     * @param id     用户ID
     * @param status 新状态 (1:正常, 0:封禁)
     */
    void changeStatus(Long id, Integer status);

    /**
     * 重置用户密码
     * <p>
     * 管理员有权将 C端用户密码重置为默认密码（如：123456）。
     * 重置后同样踢出该用户，强制重新登录。
     * 
     * @param id 用户ID
     */
    void resetPassword(Long id);

    /**
     * 退出登录
     */
    void logout();

    /**
     * 获取当前用户个人信息
     * <p>
     * 根据用户ID查询用户信息，并对手机号进行脱敏处理。
     *
     * @param userId 用户ID
     * @return 用户信息VO（已脱敏）
     */
    SysUserVO getMyInfo(Long userId);
}
