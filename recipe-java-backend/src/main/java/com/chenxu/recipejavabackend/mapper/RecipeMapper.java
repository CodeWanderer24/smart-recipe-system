package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxu.recipejavabackend.entity.Recipe;
import com.chenxu.recipejavabackend.dto.RecipeQueryDTO;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 结构化食谱主表 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增食谱：insert(Recipe entity)
 * ✅ 按ID删除：deleteById(Long id)
 * ✅ 按ID修改：updateById(Recipe entity) ← 修改基本信息用这个
 * ✅ 按ID查询：selectById(Long id)
 * ✅ 条件分页：selectPage(Page, Wrapper)
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface RecipeMapper extends BaseMapper<Recipe> {

        // =================== 查询 ===================

        /**
         * 根据菜系查询食谱（供推荐算法初步筛选）
         *
         * @param cuisineType 菜系，如 SICHUAN、CANTONESE
         * @return 该菜系的食谱列表
         */
        @Select("SELECT * FROM recipe WHERE cuisine_type = #{cuisineType}")
        List<Recipe> selectByCuisineType(@Param("cuisineType") String cuisineType);

        /**
         * 查询所有低钠食谱（高血压患者硬过滤）
         *
         * @return is_high_sodium = 0 的食谱
         */
        @Select("SELECT * FROM recipe WHERE is_high_sodium = 0")
        List<Recipe> selectLowSodiumRecipes();

        /**
         * 查询所有低GI食谱（糖尿病患者硬过滤）
         *
         * @return is_high_gi = 0 的食谱
         */
        @Select("SELECT * FROM recipe WHERE is_high_gi = 0")
        List<Recipe> selectLowGiRecipes();

        /**
         * 多条件动态分页查询（管理后台食谱列表），动态 SQL 见 XML 文件（旧版，保留兼容）
         *
         * @param page        分页对象
         * @param keyword     菜名关键字（可为 null）
         * @param cuisineType 菜系（可为 null）
         * @return 分页结果
         */
        IPage<Recipe> selectPageByCondition(
                        Page<Recipe> page,
                        @Param("keyword") String keyword,
                        @Param("cuisineType") String cuisineType);

        /**
         * 多维度富查询分页（管理后台食谱列表增强版），动态 SQL 见 XML 文件
         * <p>
         * 支持条件：菜名模糊、菜系精确、烹饪难度、最大辣度、最长烹饪时间、
         * 热量范围（min/maxKcal）、高钠/高GI标记、所需厨具。
         * 所有字段均为可选，不传则不追加对应 WHERE 子句。
         *
         * @param page  分页对象
         * @param query 多维度查询条件封装（见 {@link RecipeQueryDTO}）
         * @return 分页结果（records / total / pages）
         */
        IPage<Recipe> selectPageByQuery(
                        Page<Recipe> page,
                        @Param("query") RecipeQueryDTO query);

        // =================== 修改 ===================

        /**
         * 更新食谱总热量及高钠/高GI标记（保存食谱后由系统自动计算并回写）
         * 将三个算法结果一次性写入，减少往返数据库次数
         *
         * @param id           食谱ID
         * @param totalKcal    系统计算出的总热量
         * @param isHighSodium 是否高钠（0/1）
         * @param isHighGi     是否高GI（0/1）
         * @return 影响的行数
         */
        @Update("UPDATE recipe SET total_kcal = #{totalKcal}, is_high_sodium = #{isHighSodium}, is_high_gi = #{isHighGi} WHERE id = #{id}")
        int updateNutritionFlags(
                        @Param("id") Long id,
                        @Param("totalKcal") Integer totalKcal,
                        @Param("isHighSodium") Integer isHighSodium,
                        @Param("isHighGi") Integer isHighGi);
}
