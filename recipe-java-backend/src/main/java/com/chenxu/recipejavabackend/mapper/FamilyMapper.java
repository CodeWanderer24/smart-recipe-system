package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.Family;
import org.apache.ibatis.annotations.*;

/**
 * 家庭组主表 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增：insert(Family entity)
 * ✅ 逻辑删除：deleteById(Long id) → 触发 @TableLogic，is_deleted 改为 1
 * ✅ 按ID修改：updateById(Family entity)
 * ✅ 按ID查询：selectById(Long id)
 * ✅ 条件查询：selectList / selectPage
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface FamilyMapper extends BaseMapper<Family> {

    // =================== 查询 ===================

    /**
     * 根据创建者 userId 查询其家庭（一个用户只能创建一个家庭）
     *
     * @param creatorId 创建者用户ID
     * @return 家庭实体，不存在则返回 null
     */
    @Select("SELECT * FROM family WHERE creator_id = #{creatorId} AND is_deleted = 0")
    Family selectByCreatorId(@Param("creatorId") Long creatorId);

    /**
     * 检查某用户是否已创建过家庭（防止重复创建）
     *
     * @param creatorId 创建者用户ID
     * @return 存在的家庭数（0=未创建，1=已创建）
     */
    @Select("SELECT COUNT(*) FROM family WHERE creator_id = #{creatorId} AND is_deleted = 0")
    int countByCreatorId(@Param("creatorId") Long creatorId);

    // =================== 修改 ===================

    /**
     * 修改家庭名称（用户在"家庭设置"页面修改名称）
     *
     * @param id         家庭ID
     * @param familyName 新的家庭名称
     * @return 影响的行数
     */
    @Update("UPDATE family SET family_name = #{familyName} WHERE id = #{id} AND is_deleted = 0")
    int updateFamilyName(@Param("id") Long id, @Param("familyName") String familyName);

    // =================== 删除 ===================

    /**
     * 解散家庭（逻辑删除，将 is_deleted 改为 1）
     * 注意：BaseMapper 的 deleteById 同样会触发 @TableLogic 逻辑删除，二者效果一致。
     * 此方法是更明确的业务语义写法。
     *
     * @param id 家庭ID
     * @return 影响的行数
     */
    @Update("UPDATE family SET is_deleted = 1 WHERE id = #{id}")
    int dissolveFamily(@Param("id") Long id);
}
