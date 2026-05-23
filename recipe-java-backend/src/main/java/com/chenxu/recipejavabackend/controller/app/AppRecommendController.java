package com.chenxu.recipejavabackend.controller.app;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.service.IAppRecommendService;
import com.chenxu.recipejavabackend.vo.RecipeDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * C 端小程序 - AI 推荐接口
 * <p>
 * 提供一键生成配餐、智能替换等 AI 能力。
 *
 * @author chenxu
 */
@RestController
@RequestMapping({"/api/app/recommend", "/app/recommend"})
@RequiredArgsConstructor
@Tag(name = "App-智能推荐", description = "C端AI配餐推荐相关接口")
public class AppRecommendController {

    private final IAppRecommendService appRecommendService;

    /**
     * 一键生成家庭配餐方案
     * <p>
     * 根据当前登录用户的家庭画像，调用 Python AI 服务生成个性化配餐。
     * 返回的每道菜都包含 AI 计算的红绿灯预警标签。
     *
     * @param mealType 餐别类型（1:早餐, 2:午餐, 3:晚餐），不传默认晚餐
     * @return 带预警标签的食谱列表
     */
    @PostMapping("/generate")
    @SaCheckLogin
    @Operation(summary = "一键生成AI配餐", description = "根据家庭画像智能推荐3菜1汤，带红绿灯预警")
    public Result<List<RecipeDetailVO>> generateMealPlan(
            @RequestParam(required = false)
            @Parameter(description = "餐别类型（1:早餐, 2:午餐, 3:晚餐）")
            Integer mealType
    ) {
        List<RecipeDetailVO> result = appRecommendService.generateFamilyMealPlan(mealType);
        return Result.success(result);
    }

    /**
     * 智能替换指定食谱
     * <p>
     * 当用户不喜欢某道推荐菜时，寻找同品类、热量相近的替代品。
     *
     * @param recipeId 原食谱ID
     * @return 替代食谱详情
     */
    @PostMapping("/substitute/{recipeId}")
    @SaCheckLogin
    @Operation(summary = "智能替换食谱", description = "寻找同品类、热量相近的替代菜品")
    public Result<RecipeDetailVO> substituteRecipe(
            @PathVariable
            @Parameter(description = "原食谱ID")
            Long recipeId
    ) {
        RecipeDetailVO result = appRecommendService.substituteRecipe(recipeId);
        return Result.success(result);
    }
}
