package com.chenxu.recipejavabackend.service;

import com.chenxu.recipejavabackend.vo.RecipeDetailVO;

import java.util.List;

/**
 * C 端小程序 AI 推荐服务接口
 * <p>
 * 负责统筹调用 Python AI 服务，将推荐结果与本地食谱数据组装后返回给前端。
 *
 * @author chenxu
 */
public interface IAppRecommendService {

    /**
     * 为当前登录用户的家庭生成 AI 智能配餐方案
     * <p>
     * 流程：
     * <ol>
     * <li>获取当前用户的家庭档案（含成员画像）</li>
     * <li>调用 Python AI 服务进行硬过滤、软评分、双轨制配餐</li>
     * <li>解析 Python 返回的预警信息</li>
     * <li>查询本地数据库获取食谱完整详情</li>
     * <li>将预警标签挂载到 RecipeDetailVO 上</li>
     * </ol>
     *
     * @param mealType 餐别类型（1:早餐, 2:午餐, 3:晚餐）
     * @return 带预警标签的食谱详情列表
     */
    List<RecipeDetailVO> generateFamilyMealPlan(Integer mealType);

    /**
     * 智能替换指定食谱
     * <p>
     * 当用户不喜欢某道推荐菜时，调用 Python AI 寻找同品类、热量相近的替代品。
     *
     * @param recipeId 原食谱ID
     * @return 替代食谱详情（含预警标签）
     */
    RecipeDetailVO substituteRecipe(Long recipeId);
}
