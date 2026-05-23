package com.chenxu.recipejavabackend.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chenxu.recipejavabackend.dto.LoginDTO;
import com.chenxu.recipejavabackend.dto.RegisterDTO;
import com.chenxu.recipejavabackend.dto.SysUserQueryDTO;
import com.chenxu.recipejavabackend.entity.SysUser;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.SysUserMapper;
import com.chenxu.recipejavabackend.service.ISysUserService;
import com.chenxu.recipejavabackend.vo.SysUserVO;
import org.springframework.beans.BeanUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 用户账号业务层实现类
 * <p>
 * 继承 {@link ServiceImpl} 获得 MyBatis-Plus 完整 CRUD。
 * 所有业务校验、加密、Sa-Token 调用等核心逻辑均封装于此，Controller 层
 * 只负责接收请求和返回响应，不包含任何业务判断。
 *
 * @author chenxu
 */
@Slf4j
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements ISysUserService {

    /**
     * {@inheritDoc}
     *
     * <p>
     * 校验流程：
     * <ol>
     * <li>按手机号查询用户（内置 status=1 过滤，封禁用户不可登录）</li>
     * <li>BCrypt 比对密码</li>
     * <li>执行 Sa-Token 登录，签发 Token</li>
     * </ol>
     */
    @Override
    public String login(LoginDTO dto) {

        // 1. 根据手机号查询正常状态用户（Mapper 内置 status=1 过滤）
        SysUser user = baseMapper.selectByPhone(dto.getPhone());

        // 2. 账号不存在或已封禁
        if (user == null) {
            log.warn("[登录失败] 手机号不存在或已封禁: {}", dto.getPhone());
            throw new BusinessException("账号不存在");
        }

        // 3. BCrypt 密码比对（数据库存密文，前端传明文）
        if (!BCrypt.checkpw(dto.getPassword(), user.getPassword())) {
            log.warn("[登录失败] 密码错误, 手机号: {}", dto.getPhone());
            throw new BusinessException("密码错误");
        }

        // 4. Sa-Token 登录，生成并绑定 Token 到当前用户 ID
        StpUtil.login(user.getId());
        String tokenValue = StpUtil.getTokenValue();
        log.info("[登录成功] 用户ID: {}, 手机号: {}", user.getId(), user.getPhone());

        return tokenValue;
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * 注册流程：
     * <ol>
     * <li>校验手机号唯一性（含封禁用户，防止重复注册）</li>
     * <li>BCrypt 加密密码</li>
     * <li>构建并持久化新用户</li>
     * <li>注册成功后自动登录，返回 Token</li>
     * </ol>
     */
    @Override
    public String register(RegisterDTO dto) {

        // 1. 校验手机号唯一性（countByPhone 不过滤 status，防止封禁账号重新注册）
        int count = baseMapper.countByPhone(dto.getPhone());
        if (count > 0) {
            log.warn("[注册失败] 手机号已被注册: {}", dto.getPhone());
            throw new BusinessException("该手机号已被注册");
        }

        // 2. 构建新用户实体
        SysUser newUser = new SysUser();
        newUser.setPhone(dto.getPhone());

        // 3. BCrypt 加密密码（内部自动生成随机 salt，每次结果不同，安全性极高）
        newUser.setPassword(BCrypt.hashpw(dto.getPassword()));

        // 4. 处理昵称：未填则默认「用户_手机后四位」
        String nickname = (dto.getNickname() != null && !dto.getNickname().isBlank())
                ? dto.getNickname()
                : "用户_" + dto.getPhone().substring(dto.getPhone().length() - 4);
        newUser.setNickname(nickname);

        // 5. 账号状态默认正常
        newUser.setStatus(1);

        // 6. 持久化至数据库（createTime / updateTime 由 AutoFillHandler 自动填充）
        save(newUser);
        log.info("[注册成功] 用户ID: {}, 手机号: {}, 昵称: {}", newUser.getId(), newUser.getPhone(), newUser.getNickname());

        // 7. 注册后自动登录，省去前端额外一次请求
        StpUtil.login(newUser.getId());
        return StpUtil.getTokenValue();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IPage<SysUserVO> pageUsers(SysUserQueryDTO query) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();

        // 昵称模糊查询
        if (query.getNickname() != null && !query.getNickname().isBlank()) {
            wrapper.like(SysUser::getNickname, query.getNickname());
        }

        // 手机号精确匹配
        if (query.getPhone() != null && !query.getPhone().isBlank()) {
            wrapper.eq(SysUser::getPhone, query.getPhone());
        }

        // 按注册时间倒序
        wrapper.orderByDesc(SysUser::getCreateTime);

        // mybatis-plus 查询原实体
        Page<SysUser> entityPage = this.page(new Page<>(query.getPageNo(), query.getPageSize()), wrapper);

        // 将 Entity 转为 VO (脱敏、去密码)
        Page<SysUserVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());

        voPage.setRecords(entityPage.getRecords().stream().map(user -> {
            SysUserVO vo = new SysUserVO();
            BeanUtils.copyProperties(user, vo);
            vo.desensitizePhone(); // 手机号打码
            return vo;
        }).toList());

        return voPage;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void changeStatus(Long id, Integer status) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }

        // 状态未变，直接返回
        if (user.getStatus().equals(status)) {
            return;
        }

        user.setStatus(status);
        updateById(user);

        // 如果是封禁操作 (status == 0)，则强制踢出其已有的会话
        if (status == 0) {
            log.info("[账号封禁] 管理员封禁了账号: {} ({}), 并将其强制踢出", user.getPhone(), user.getId());
            try {
                StpUtil.kickout(id);
            } catch (Exception e) {
                // 如果本就没登录，可能会有异常或无操作，不影响封禁本身
            }
        } else {
            log.info("[账号解封] 管理员解封了账号: {} ({})", user.getPhone(), user.getId());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void resetPassword(Long id) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }

        // 默认重置为 123456
        String defaultPwd = "123456";
        user.setPassword(BCrypt.hashpw(defaultPwd));
        updateById(user);

        log.info("[重置密码] 管理员重置了账号: {} ({}) 的密码，并将其强制下线", user.getPhone(), user.getId());
        // 密码变更后强制其重新登录
        try {
            StpUtil.kickout(id);
        } catch (Exception e) {
            // ignore
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void logout() {
        StpUtil.logout();
        log.info("[退出登录] 管理员主动退出登录");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SysUserVO getMyInfo(Long userId) {
        SysUser user = getById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        SysUserVO vo = new SysUserVO();
        BeanUtils.copyProperties(user, vo);
        vo.desensitizePhone(); // 手机号脱敏处理

        return vo;
    }
}
