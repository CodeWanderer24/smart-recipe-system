package com.chenxu.recipejavabackend.service;

import com.chenxu.recipejavabackend.dto.AppLoginDTO;
import com.chenxu.recipejavabackend.dto.SendCodeDTO;
import com.chenxu.recipejavabackend.vo.AppLoginVO;

/**
 * C 端小程序用户认证 Service 接口
 * <p>
 * 负责处理手机号+验证码的登录/注册一体化业务流程。
 * 区别于 Web 端的密码登录，C 端不需要密码，基于手机号的唯一性完成身份识别。
 *
 * @author chenxu
 */
public interface IAppAuthService {

    /**
     * 发送手机验证码（模拟版）
     * <p>
     * 生成6位随机数字验证码，以 {@code code:{phone}} 为 Key 存入 Redis，有效期5分钟。
     * <b>毕设演示模式</b>：验证码直接返回给前端（或打印到控制台），无需真实SMS发送。
     *
     * @param dto 包含目标手机号的请求体
     * @return 生成的验证码（演示模式直接返回，生产环境应返回 null 并通过 SMS 发送）
     */
    String sendCode(SendCodeDTO dto);

    /**
     * 手机号+验证码登录/注册（一体化）
     * <p>
     * 核心业务逻辑（有则登录，无则注册）：
     * <ol>
     * <li>从 Redis 中取出验证码并与前端传入的 code 进行比对。</li>
     * <li>比对成功后，立即删除 Redis 中的验证码（一次性使用）。</li>
     * <li>查询 sys_user 表，判断该手机号是否已注册：
     * <ul>
     * <li>若<b>不存在</b>：自动创建新用户（生成随机昵称），标记为新用户。</li>
     * <li>若<b>已存在</b>：直接走登录流程，并检查账号是否被封禁。</li>
     * </ul>
     * </li>
     * <li>调用 {@code StpUtil.login(userId)} 创建 Sa-Token 会话，获取 Token。</li>
     * <li>返回 {@link AppLoginVO}，包含 Token、用户基础信息和新用户标识。</li>
     * </ol>
     *
     * @param dto 包含手机号和验证码的登录请求体
     * @return 登录成功响应（Token + 用户信息 + 是否新用户）
     */
    AppLoginVO login(AppLoginDTO dto);
}
