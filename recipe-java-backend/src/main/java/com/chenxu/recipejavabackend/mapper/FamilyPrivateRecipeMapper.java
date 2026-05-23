package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.FamilyPrivateRecipe;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 家庭私房菜谱表 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增私房菜：insert(FamilyPrivateRecipe entity)
 * ✅ 按ID删除：deleteById(Long id)
 * ✅ 按ID修改：updateById(FamilyPrivateRecipe entity) ← 修改菜名/步骤
 * ✅ 按ID查询：selectById(Long id)
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface FamilyPrivateRecipeMapper extends BaseMapper<FamilyPrivateRecipe> {

    // =================== 查询 ===================

    /**
     * 查询某家庭的所有私房菜（数据严格隔离：只看自己家的，绝不跨家庭）
     *
     * @param familyId 家庭ID
     * @return 该家庭的私房菜列表，按创建时间倒序
     */
    @Select("SELECT * FROM family_private_recipe WHERE family_id = #{familyId} ORDER BY create_time DESC")
    List<FamilyPrivateRecipe> selectByFamilyId(@Param("familyId") Long familyId);

    /**
     * 统计某家庭的私房菜数量
     *
     * @param familyId 家庭ID
     * @return 私房菜数量
     */
    @Select("SELECT COUNT(*) FROM family_private_recipe WHERE family_id = #{familyId}")
    int countByFamilyId(@Param("familyId") Long familyId);

    /**
     * 在某家庭内通过菜名关键字搜索私房菜
     *
     * @param familyId 家庭ID（确保数据隔离）
     * @param keyword  搜索关键字
     * @return 匹配的私房菜列表
     */
    @Select("SELECT * FROM family_private_recipe WHERE family_id = #{familyId} AND recipe_name LIKE CONCAT('%', #{keyword}, '%')")
    List<FamilyPrivateRecipe> selectByFamilyIdAndKeyword(
            @Param("familyId") Long familyId,
            @Param("keyword") String keyword);

    // =================== 修改 ===================

    /**
     * 更新估算热量（系统后台异步计算完成后回写）
     *
     * @param id            私房菜ID
     * @param estimatedKcal 估算的热量（kcal）
     * @return 影响的行数
     */
    @Update("UPDATE family_private_recipe SET estimated_kcal = #{estimatedKcal} WHERE id = #{id}")
    int updateEstimatedKcal(@Param("id") Long id, @Param("estimatedKcal") Integer estimatedKcal);

    // =================== 删除 ===================

    /**
     * 删除某家庭下的全部私房菜（解散家庭时级联清理）
     *
     * @param familyId 家庭ID
     * @return 删除的行数
     */
    @Delete("DELETE FROM family_private_recipe WHERE family_id = #{familyId}")
    int deleteByFamilyId(@Param("familyId") Long familyId);
}
