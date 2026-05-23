package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.FamilyMember;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 家庭成员基础生理表 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增成员：insert(FamilyMember entity)
 * ✅ 按ID删除：deleteById(Long id)
 * ✅ 按ID修改：updateById(FamilyMember entity) ← 修改身高体重等用这个
 * ✅ 按ID查询：selectById(Long id)
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface FamilyMemberMapper extends BaseMapper<FamilyMember> {

    // =================== 查询 ===================

    /**
     * 根据家庭ID查询该家庭的全部成员列表
     *
     * @param familyId 家庭ID
     * @return 成员列表
     */
    @Select("SELECT * FROM family_member WHERE family_id = #{familyId} ORDER BY id ASC")
    List<FamilyMember> selectByFamilyId(@Param("familyId") Long familyId);

    /**
     * 根据绑定的系统账号 userId 查询成员
     *
     * @param userId 系统用户ID
     * @return 成员实体
     */
    @Select("SELECT * FROM family_member WHERE user_id = #{userId} LIMIT 1")
    FamilyMember selectByUserId(@Param("userId") Long userId);

    /**
     * 统计某家庭的成员人数（用于判断是否超出最大人数限制：6人）
     *
     * @param familyId 家庭ID
     * @return 当前成员数量
     */
    @Select("SELECT COUNT(*) FROM family_member WHERE family_id = #{familyId}")
    int countByFamilyId(@Param("familyId") Long familyId);

    // =================== 修改 ===================

    /**
     * 快速更新成员体重（单独更新体重字段，避免 updateById 把其他字段也带进去）
     * 用于用户在"体重追踪"功能里只改体重的场景
     *
     * @param id     成员ID
     * @param weight 新体重（kg，两位小数）
     * @return 影响的行数
     */
    @Update("UPDATE family_member SET weight = #{weight}, update_time = NOW() WHERE id = #{id}")
    int updateWeightById(@Param("id") Long id, @Param("weight") java.math.BigDecimal weight);

    // =================== 删除 ===================

    /**
     * 删除某家庭下的全部成员（解散家庭时联级清理成员数据）
     *
     * @param familyId 家庭ID
     * @return 删除的行数
     */
    @Delete("DELETE FROM family_member WHERE family_id = #{familyId}")
    int deleteByFamilyId(@Param("familyId") Long familyId);
}
