package com.chenxu.recipejavabackend.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chenxu.recipejavabackend.dto.AppLoginDTO;
import com.chenxu.recipejavabackend.dto.SendCodeDTO;
import com.chenxu.recipejavabackend.entity.SysUser;
import com.chenxu.recipejavabackend.entity.UserPointsBadge;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.SysUserMapper;
import com.chenxu.recipejavabackend.mapper.UserPointsBadgeMapper;
import com.chenxu.recipejavabackend.service.IAppAuthService;
import com.chenxu.recipejavabackend.vo.AppLoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/**
 * C 端小程序用户认证 Service 实现类
 * <p>
 * 负责：验证码生成与 Redis 存储、手机号+验证码登录/注册一体化逻辑。
 * 采用构造器注入（@RequiredArgsConstructor），符合 Spring 最佳实践。
 *
 * @author chenxu
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppAuthServiceImpl implements IAppAuthService {

    /**
     * Redis Key 前缀，格式为 code:{手机号}
     */
    private static final String CODE_KEY_PREFIX = "code:";

    /**
     * 验证码有效期（分钟）
     */
    private static final long CODE_EXPIRE_MINUTES = 5L;

    /**
     * 自动注册昵称前缀（后拼接手机号后4位）
     */
    private static final String NICKNAME_PREFIX = "用户";

    private final StringRedisTemplate redisTemplate;
    private final SysUserMapper sysUserMapper;
    private final UserPointsBadgeMapper userPointsBadgeMapper;

    // ========================== 发送验证码 ==========================

    /**
     * {@inheritDoc}
     * <p>
     * 实现细节：
     * <ul>
     * <li>使用 Hutool {@link RandomUtil#randomNumbers(int)} 生成6位纯数字验证码。</li>
     * <li>以 {@code code:{phone}} 为 Key 写入 Redis，TTL = 5 分钟。</li>
     * <li>后台打印日志（控制台可见），演示模式同时将验证码返回给前端。</li>
     * </ul>
     *
     * @param dto 包含目标手机号的请求体
     * @return 6位验证码（演示模式）
     */
    @Override
    public String sendCode(SendCodeDTO dto) {
        String phone = dto.getPhone();

        // 1. 生成6位随机数字验证码
        String code = RandomUtil.randomNumbers(6);

        // 2. 存入 Redis，key = "code:{phone}", 有效期 5 分钟
        String redisKey = CODE_KEY_PREFIX + phone;
        redisTemplate.opsForValue().set(redisKey, code, CODE_EXPIRE_MINUTES, TimeUnit.MINUTES);

        // 3. 打印到控制台（毕设演示用，生产环境替换为 SMS 发送）
        log.info("【验证码发送】手机号: {}, 验证码: {}, 有效期: {}分钟", phone, code, CODE_EXPIRE_MINUTES);

        // 4. 演示模式：直接返回验证码给前端（省去短信网关配置）
        return code;
    }

    // ========================== 登录/注册 ==========================

    /**
     * {@inheritDoc}
     * <p>
     * 实现细节：
     * <ol>
     * <li><b>验证码校验</b>：从 Redis 取出并对比，不匹配则抛出 {@link BusinessException}。</li>
     * <li><b>验证码销毁</b>：比对成功后立即从 Redis 删除，确保一次性使用，防止重放攻击。</li>
     * <li><b>封禁检测</b>：如果账号已存在但状态为封禁（status=0），直接拒绝登录。</li>
     * <li><b>自动注册</b>：手机号不存在时，创建新用户，昵称格式为"用户{手机后4位}"。</li>
     * <li><b>Sa-Token 登录</b>：{@code StpUtil.login(userId)}
     * 创建会话，{@code getTokenInfo()} 获取完整Token信息。</li>
     * </ol>
     *
     * @param dto 包含手机号和验证码的登录请求体
     * @return AppLoginVO（Token + 用户信息 + 新用户标识）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppLoginVO login(AppLoginDTO dto) {
        String phone = dto.getPhone();
        String inputCode = dto.getCode();

        // ---------- Step 1: 校验验证码 ----------
        String redisKey = CODE_KEY_PREFIX + phone;
        String cachedCode = redisTemplate.opsForValue().get(redisKey);

        if (cachedCode == null) {
            throw new BusinessException("验证码已过期，请重新获取");
        }
        if (!cachedCode.equals(inputCode)) {
            throw new BusinessException("验证码错误，请重新输入");
        }

        // ---------- Step 2: 验证码一次性销毁，防止重放 ----------
        redisTemplate.delete(redisKey);

        // ---------- Step 3: 查询用户是否已注册 ----------
        SysUser existingUser = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getPhone, phone));

        boolean isNewUser = false;
        SysUser loginUser;

        if (existingUser == null) {
            // ---------- Step 4a: 自动注册新用户 ----------
            loginUser = new SysUser();
            loginUser.setPhone(phone);
            // C 端不需要密码，设置一个随机占位密码（避免数据库非空约束）
            loginUser.setPassword("NO_PASSWORD_" + RandomUtil.randomString(16));
            // 昵称格式：用户XXXX（手机号后4位）
            loginUser.setNickname(NICKNAME_PREFIX + phone.substring(phone.length() - 4));
            loginUser.setStatus(1); // 默认正常状态

            sysUserMapper.insert(loginUser);
            isNewUser = true;
            log.info("【新用户注册】手机号: {} 自动注册成功，用户ID: {}", phone, loginUser.getId());

            // ---------- Step 4b: 初始化积分记录 ----------
            UserPointsBadge badge = new UserPointsBadge();
            badge.setUserId(loginUser.getId());
            badge.setPointsBalance(0);
            badge.setBadgesJson(new ArrayList<>());
            userPointsBadgeMapper.insert(badge);
            log.info("【积分初始化】用户 {} 的积分记录已初始化，积分为 0", loginUser.getId());
        } else {
            // ---------- Step 4b: 已有用户，检查封禁状态 ----------
            if (existingUser.getStatus() != null && existingUser.getStatus() == 0) {
                throw new BusinessException("该账号已被封禁，请联系管理员");
            }
            loginUser = existingUser;
            log.info("【用户登录】手机号: {} 登录成功，用户ID: {}", phone, loginUser.getId());
        }

        // ---------- Step 5: 调用 Sa-Token 创建会话 ----------
        StpUtil.login(loginUser.getId());

        // ---------- Step 6: 组装并返回 VO ----------
        return AppLoginVO.builder()
                .token(StpUtil.getTokenValue())
                .tokenName(StpUtil.getTokenName())
                // Long -> String，避免 JS Number 精度丢失（超过 53bit 的 Long 在 JS 端会被截断）
                .userId(String.valueOf(loginUser.getId()))
                .nickname(loginUser.getNickname())
                .status(loginUser.getStatus())
                .isNewUser(isNewUser)
                .build();
    }
}
