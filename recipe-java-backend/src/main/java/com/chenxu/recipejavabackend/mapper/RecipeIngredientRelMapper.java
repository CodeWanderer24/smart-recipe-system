package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.RecipeIngredientRel;
import com.chenxu.recipejavabackend.vo.RecipeIngredientDetailVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 食谱-食材关联表 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 单条新增：insert(RecipeIngredientRel entity)
 * ✅ 按ID删除：deleteById(Long id)
 * ✅ 按ID修改：updateById(RecipeIngredientRel entity) ← 改克数/处理方式
 * ✅ 按ID查询：selectById(Long id)
 * 注意：批量新增请在 Service 层调用 saveBatch()
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface RecipeIngredientRelMapper extends BaseMapper<RecipeIngredientRel> {

    // =================== 查询 ===================

    /**
     * 根据食谱ID查询该食谱的所有食材关联（生成购物清单、计算总热量的入口）
     *
     * @param recipeId 食谱ID
     * @return 该食谱下的所有食材关联记录
     */
    @Select("SELECT * FROM recipe_ingredient_rel WHERE recipe_id = #{recipeId}")
    List<RecipeIngredientRel> selectByRecipeId(@Param("recipeId") Long recipeId);

    /**
     * 根据多个食谱ID批量查询（生成周购物清单，避免 N+1 查询），动态 SQL 见 XML 文件
     *
     * @param recipeIds 食谱ID列表
     * @return 所有匹配的关联记录
     */
    List<RecipeIngredientRel> selectByRecipeIds(@Param("recipeIds") List<Long> recipeIds);

    /**
     * 查询某食谱中【允许智能替换】的食材关联（推荐算法替换时使用）
     *
     * @param recipeId 食谱ID
     * @return is_substitutable = 1 的关联列表
     */
    @Select("SELECT * FROM recipe_ingredient_rel WHERE recipe_id = #{recipeId} AND is_substitutable = 1")
    List<RecipeIngredientRel> selectSubstitutableByRecipeId(@Param("recipeId") Long recipeId);

    // =================== 删除 ===================

    /**
     * 按食谱ID删除全部关联食材（编辑食谱时"先删后存"策略）
     *
     * @param recipeId 食谱ID
     * @return 删除的行数
     */
    @Delete("DELETE FROM recipe_ingredient_rel WHERE recipe_id = #{recipeId}")
    int deleteByRecipeId(@Param("recipeId") Long recipeId);

    // =================== 修改 ===================

    /**
     * 修改某个食材关联的所需克数（用户在食谱编辑页修改单个食材用量）
     *
     * @param id      关联记录ID
     * @param amountG 新的克数
     * @return 影响的行数
     */
    @Update("UPDATE recipe_ingredient_rel SET amount_g = #{amountG} WHERE id = #{id}")
    int updateAmountById(@Param("id") Long id, @Param("amountG") Integer amountG);

    /**
     * 联表查询：根据食谱ID，同时获取关联信息（recipe_ingredient_rel）
     * 和食材营养数据（ingredient_base），一次 SQL 完成三表联查。
     * <p>
     * 使用 XML resultMap 映射，避免字段冲突（两表均有 id 字段需别名区分）。
     * 返回结果供 Service 层调用 {@code calculateContributions()} 后组装 VO。
     *
     * @param recipeId 食谱ID
     * @return 包含用量信息和营养原数据的 VO 列表
     */
    List<RecipeIngredientDetailVO> selectWithIngredientByRecipeId(@Param("recipeId") Long recipeId);
}
