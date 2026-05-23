package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.SysUser;
import org.apache.ibatis.annotations.*;

/**
 * 用户账号主表 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD，无需重复定义，直接调用即可】
 * ✅ 新增：insert(SysUser entity)
 * ✅ 按ID删除：deleteById(Long id)
 * ✅ 按ID修改：updateById(SysUser entity)
 * ✅ 按ID查询：selectById(Long id)
 * ✅ 条件查询：selectList(Wrapper) / selectPage(Page, Wrapper)
 * ============================================================
 *
 * 下方仅扩展 BaseMapper 无法满足的【业务专属操作】
 *
 * @author chenxu
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    // =================== 查询 ===================

    /**
     * 根据手机号查询用户（登录时使用，只查 status=1 的正常用户）
     *
     * @param phone 手机号
     * @return 用户实体，不存在则返回 null
     */
    @Select("SELECT * FROM sys_user WHERE phone = #{phone} AND status = 1")
    SysUser selectByPhone(@Param("phone") String phone);

    /**
     * 检查手机号是否已被注册（注册时校验唯一性）
     *
     * @param phone 手机号
     * @return 存在的记录数（0=未注册，1=已注册）
     */
    @Select("SELECT COUNT(*) FROM sys_user WHERE phone = #{phone}")
    int countByPhone(@Param("phone") String phone);

    // =================== 修改 ===================

    /**
     * 修改用户账号状态（管理员封禁/解禁用户专用）
     * 使用原子 UPDATE，而不是先 selectById 再 updateById，避免多余的查询
     *
     * @param id     用户ID
     * @param status 新状态（1:正常，0:封禁）
     * @return 影响的行数
     */
    @Update("UPDATE sys_user SET status = #{status} WHERE id = #{id}")
    int updateStatusById(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 修改用户密码（用于"忘记密码"重置或主动改密场景）
     * 传入的 newPassword 必须是 BCrypt 加密后的密文
     *
     * @param id          用户ID
     * @param newPassword BCrypt 加密后的新密码密文
     * @return 影响的行数
     */
    @Update("UPDATE sys_user SET password = #{newPassword}, update_time = NOW() WHERE id = #{id}")
    int updatePasswordById(@Param("id") Long id, @Param("newPassword") String newPassword);

    /**
     * 修改用户昵称（用户在"我的"页面修改昵称）
     *
     * @param id       用户ID
     * @param nickname 新昵称
     * @return 影响的行数
     */
    @Update("UPDATE sys_user SET nickname = #{nickname}, update_time = NOW() WHERE id = #{id}")
    int updateNicknameById(@Param("id") Long id, @Param("nickname") String nickname);

    /**
     * 删除用户（用于"删除账号"场景）
     *
     * @param id 用户ID
     * @return 影响的行数
     */
    @Delete("DELETE FROM sys_user WHERE id = #{id}")
    int deleteUserById(@Param("id") Long id);

}
