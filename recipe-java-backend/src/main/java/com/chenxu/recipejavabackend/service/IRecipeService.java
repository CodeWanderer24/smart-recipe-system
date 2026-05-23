package com.chenxu.recipejavabackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.chenxu.recipejavabackend.dto.RecipeQueryDTO;
import com.chenxu.recipejavabackend.dto.RecipeSaveDTO;
import com.chenxu.recipejavabackend.dto.RecipeUpdateDTO;
import com.chenxu.recipejavabackend.entity.Recipe;
import com.chenxu.recipejavabackend.vo.RecipeDetailVO;

import java.util.List;

/**
 * 食谱管理业务层接口
 * <p>
 * 继承 {@link IService} 获得 MyBatis-Plus 完整 CRUD，并扩展食谱特有的业务方法。
 * 核心特性：
 * <ul>
 * <li><b>事务性保存/修改</b>：写入主表 + 关联表 + 回写营养标记，全程原子化</li>
 * <li><b>营养计算引擎</b>：保存时自动计算7项营养汇总并打标</li>
 * <li><b>级联删除</b>：删除食谱时同步清除 recipe_ingredient_rel 中的关联数据</li>
 * </ul>
 *
 * @author chenxu
 */
public interface IRecipeService extends IService<Recipe> {

    /**
     * 新增食谱（事务版）
     * <p>
     * 事务流程：
     * <ol>
     * <li>写入 recipe 主表，主键自动回填</li>
     * <li>为 ingredientList 每项补填 recipeId，批量写入 recipe_ingredient_rel</li>
     * <li>调用营养计算引擎汇总7项营养值</li>
     * <li>回写 total_kcal / is_high_sodium / is_high_gi 到 recipe 主表</li>
     * </ol>
     *
     * @param dto 新增请求体（含食材用量列表）
     * @throws com.chenxu.recipejavabackend.exception.BusinessException 食材不存在时
     */
    void saveRecipe(RecipeSaveDTO dto);

    /**
     * 修改食谱（事务版，食材列表「先删后存」）
     * <p>
     * 事务流程：
     * <ol>
     * <li>校验食谱是否存在</li>
     * <li>删除 recipe_ingredient_rel 中此食谱的全部旧关联</li>
     * <li>重新批量插入新食材列表</li>
     * <li>重新计算营养并回写主表</li>
     * <li>更新 recipe 主表基础信息</li>
     * </ol>
     *
     * @param dto 修改请求体（含 id + 新食材用量列表）
     */
    void updateRecipe(RecipeUpdateDTO dto);

    /**
     * 重新计算并更新指定食谱的营养数据（通常由食材营养数据变更触发）
     * 
     * @param recipeId 食谱ID
     */
    void recalculateRecipeNutrition(Long recipeId);

    /**
     * 删除食谱（级联删除关联表数据）
     * <p>
     * 先删 recipe_ingredient_rel 中此食谱的所有关联，再删 recipe 主表记录，
     * 保证数据库不留孤儿记录。
     *
     * @param id 食谱ID
     * @throws com.chenxu.recipejavabackend.exception.BusinessException 食谱不存在时
     */
    void deleteRecipe(Long id);

    /**
     * 查询食谱完整详情（三表联查 + 营养汇总）
     * <p>
     * 查询流程：
     * <ol>
     * <li>查 recipe 主表</li>
     * <li>调用 {@code selectWithIngredientByRecipeId} 三表联查获取食材列表</li>
     * <li>调用每个 VO 的 {@code calculateContributions()} 计算贡献值</li>
     * <li>汇总营养面板（含 allergenSet 并集）</li>
     * <li>赋值 coverUrl（直接来自 recipe.cover_url，无封面则为 null）</li>
     * </ol>
     *
     * @param id 食谱ID
     * @return 完整食谱 VO（含食材详情和营养面板）
     * @throws com.chenxu.recipejavabackend.exception.BusinessException 食谱不存在时
     */
    RecipeDetailVO getDetail(Long id);

    /**
     * 分页查询食谱列表（旧版：仅支持菜名关键字 + 菜系）
     *
     * @param pageNo      当前页码（从 1 开始）
     * @param pageSize    每页条数
     * @param keyword     菜名关键字（选填）
     * @param cuisineType 菜系（选填）
     * @return MyBatis-Plus 分页结果
     */
    IPage<Recipe> pageRecipes(int pageNo, int pageSize, String keyword, String cuisineType);

    /**
     * 多维度富查询分页（增强版）
     * <p>
     * 在旧版基础上新增：难度、最大辣度、最长烹饪时间、热量范围、高钠/高GI标记、所需厨具。
     * 所有条件均为可选，不传则忽略。
     *
     * @param query 多维度查询条件 DTO（含分页参数）
     * @return MyBatis-Plus 分页结果
     */
    IPage<Recipe> pageRecipesByQuery(RecipeQueryDTO query);

    /**
     * 更新食谱状态（上架/下架）
     *
     * @param id     食谱ID
     * @param status 状态（0:下架，1:上架）
     */
    void updateRecipeStatus(Long id, Integer status);

    /**
     * 获取所有不重复的菜系类型列表（供筛选下拉框使用）
     *
     * @return 菜系名称列表，如：["SICHUAN", "CANTONESE"]
     */
    List<String> listCuisineTypes();
}
