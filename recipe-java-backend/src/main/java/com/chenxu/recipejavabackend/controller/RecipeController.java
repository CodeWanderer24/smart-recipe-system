package com.chenxu.recipejavabackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.RecipeQueryDTO;
import com.chenxu.recipejavabackend.dto.RecipeSaveDTO;
import com.chenxu.recipejavabackend.dto.RecipeUpdateDTO;
import com.chenxu.recipejavabackend.entity.Recipe;
import com.chenxu.recipejavabackend.service.IRecipeService;
import com.chenxu.recipejavabackend.vo.RecipeDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 食谱管理控制器
 * <p>
 * 提供食谱的完整 CRUD 接口，Controller 层零业务逻辑，全部委托 {@link IRecipeService} 处理。
 * <p>
 * <b>接口概览</b>：
 * <ul>
 * <li>{@code POST   /api/recipe/save} - 新增食谱（事务，含营养计算）</li>
 * <li>{@code PUT    /api/recipe/update} - 修改食谱（食材列表先删后存，重算营养）</li>
 * <li>{@code DELETE /api/recipe/delete/{id}} - 删除食谱（级联删关联表）</li>
 * <li>{@code GET /api/recipe/detail/{id}} - 查询完整详情（三表联查 + 营养面板）</li>
 * <li>{@code GET    /api/recipe/page} - 分页列表（菜名关键字 + 菜系筛选）</li>
 * <li>{@code GET    /api/recipe/cuisine-types} - 所有不重复的菜系列表</li>
 * </ul>
 *
 * @author chenxu
 */
@Tag(name = "食谱管理", description = "食谱CRUD、三表联查详情（含营养面板）、分页查询")
@RestController
@RequestMapping("/recipe")
@RequiredArgsConstructor
public class RecipeController {

    private final IRecipeService recipeService;

    // =================== 写操作 ===================

    /**
     * 新增食谱
     * <p>
     * 后端自动计算总热量、高钠/高GI标记并存入数据库，前端无需传入营养数据。
     *
     * @param dto 新增请求体（recipeName + ingredientList 必填）
     * @return 操作成功响应
     */
    @Operation(summary = "新增食谱", description = "事务写入：主表 + 食材关联表 + 自动计算营养并打标")
    @PostMapping("/save")
    public Result<Void> save(@Valid @RequestBody RecipeSaveDTO dto) {
        recipeService.saveRecipe(dto);
        return Result.success("食谱新增成功", null);
    }

    /**
     * 修改食谱
     * <p>
     * 食材列表执行「先删后存」策略，更新后触发营养重算。
     *
     * @param dto 修改请求体（id 必填）
     * @return 操作成功响应
     */
    @Operation(summary = "修改食谱", description = "食材列表先删后存，重新计算营养并回写")
    @PutMapping("/update")
    public Result<Void> update(@Valid @RequestBody RecipeUpdateDTO dto) {
        recipeService.updateRecipe(dto);
        return Result.success("食谱修改成功", null);
    }

    /**
     * 修改食谱上架/下架状态
     *
     * @param id     食谱ID
     * @param status 状态（0:下架/草稿，1:上架）
     * @return 操作成功响应
     */
    @Operation(summary = "修改食谱状态", description = "修改食谱上架/下架状态")
    @PutMapping("/status/{id}/{status}")
    public Result<Void> updateStatus(
            @Parameter(description = "食谱ID", required = true) @PathVariable Long id,
            @Parameter(description = "状态：0=下架，1=上架", required = true) @PathVariable Integer status) {
        recipeService.updateRecipeStatus(id, status);
        return Result.success("食谱状态修改成功", null);
    }

    /**
     * 删除食谱
     * <p>
     * 级联删除：先清除 recipe_ingredient_rel 中的关联数据，再删主表。
     *
     * @param id 食谱ID
     * @return 操作成功响应
     */
    @Operation(summary = "删除食谱", description = "级联删除主表和关联表数据")
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(
            @Parameter(description = "食谱ID", required = true) @PathVariable Long id) {
        recipeService.deleteRecipe(id);
        return Result.success("食谱删除成功", null);
    }

    // =================== 读操作 ===================

    /**
     * 查询食谱完整详情
     * <p>
     * 一次请求返回：基础信息 + 食材详情列表（含各食材营养贡献值）+ 汇总营养面板 + 封面URL。
     * 封面图直接读取 recipe.cover_url 字段，无封面则返回 null。
     *
     * @param id 食谱ID
     * @return 完整食谱 VO（含三表联查数据和7项营养汇总）
     */
    @Operation(summary = "查询食谱详情", description = "三表联查：recipe + recipe_ingredient_rel + ingredient_base，含完整营养汇总面板")
    @GetMapping("/detail/{id}")
    public Result<RecipeDetailVO> detail(
            @Parameter(description = "食谱ID", required = true) @PathVariable Long id) {
        return Result.success(recipeService.getDetail(id));
    }

    /**
     * 分页查询食谱列表
     * <p>
     * 支持菜名关键字模糊搜索 + 菜系精确筛选，条件均可选。
     * 列表页只返回主表字段（不含食材详情），详情请调用 {@code GET /detail/{id}}。
     *
     * @param pageNo      当前页码，默认 1
     * @param pageSize    每页条数，默认 10
     * @param keyword     菜名关键字（选填）
     * @param cuisineType 菜系（选填）
     * @return MyBatis-Plus 分页结果
     */
    @Operation(summary = "分页查询食谱列表", description = "支持菜名关键字模糊搜索 + 菜系精确筛选")
    @GetMapping("/page")
    public Result<IPage<Recipe>> page(
            @Parameter(description = "当前页码", example = "1") @RequestParam(defaultValue = "1") int pageNo,

            @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") int pageSize,

            @Parameter(description = "菜名关键字（选填）", example = "番茄") @RequestParam(required = false) String keyword,

            @Parameter(description = "菜系（选填）", example = "CANTONESE") @RequestParam(required = false) String cuisineType) {

        return Result.success(recipeService.pageRecipes(pageNo, pageSize, keyword, cuisineType));
    }

    /**
     * 多维度富查询食谱列表（增强版分页）
     * <p>
     * 在基础菜名/菜系筛选之上，新增支持：
     * <ul>
     * <li>烹饪难度（difficulty：1=简单 2=中等 3=困难）</li>
     * <li>最大辣度上限（maxSpicinessLevel：0~3，传入1则查不辣+微辣）</li>
     * <li>最长烹饪时间（maxPrepTime：分钟，传入30则查"30分钟快手菜"）</li>
     * <li>热量范围（minKcal / maxKcal）- 减脂/增肌场景</li>
     * <li>高钠标记（isHighSodium：0/1）- 高血压患者传入0过滤高钠食谱</li>
     * <li>高GI标记（isHighGi：0/1）- 糖尿病患者传入0过滤高GI食谱</li>
     * <li>所需厨具（reqAppliance：OVEN/AIR_FRYER/MICROWAVE；传入 NONE 则查无特殊设备要求）</li>
     * </ul>
     * 所有参数均可选，不传则忽略该条件。
     *
     * @param pageNo            当前页码，默认 1
     * @param pageSize          每页条数，默认 10
     * @param keyword           菜名关键字（选填）
     * @param cuisineType       菜系（选填）
     * @param difficulty        难度（选填）
     * @param maxSpicinessLevel 最大辣度上限（选填）
     * @param maxPrepTime       最长烹饪时间（分钟，选填）
     * @param minKcal           热量下限 kcal（选填）
     * @param maxKcal           热量上限 kcal（选填）
     * @param isHighSodium      高钠标记 0/1（选填）
     * @param isHighGi          高GI标记 0/1（选填）
     * @param reqAppliance      所需厨具（选填，NONE 表示无特殊要求）
     * @return 分页结果
     */
    @Operation(summary = "多维度富查询食谱", description = "支持：菜名模糊、菜系、难度、辣度上限、烹饪时间、热量范围、高钠/高GI标记、厨具筛选。所有条件均可选")
    @GetMapping("/query")
    public Result<IPage<Recipe>> queryPage(@org.springdoc.core.annotations.ParameterObject RecipeQueryDTO query) {
        return Result.success(recipeService.pageRecipesByQuery(query));
    }

    /**
     * 获取所有不重复的菜系列表
     * <p>
     * 数据来源于 recipe 表实际数据，供管理后台分类筛选下拉框使用。
     *
     * @return 菜系名称列表，如：["CANTONESE", "NORTHERN", "SICHUAN"]
     */
    @Operation(summary = "获取所有菜系列表", description = "获取recipe表中所有不重复的菜系，用于筛选下拉框")
    @GetMapping("/cuisine-types")
    public Result<List<String>> cuisineTypes() {
        return Result.success(recipeService.listCuisineTypes());
    }
}
