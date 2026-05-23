package com.chenxu.recipejavabackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.IngredientAddDTO;
import com.chenxu.recipejavabackend.dto.IngredientQueryDTO;
import com.chenxu.recipejavabackend.dto.IngredientUpdateDTO;
import com.chenxu.recipejavabackend.entity.IngredientBase;
import com.chenxu.recipejavabackend.service.IIngredientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import com.chenxu.recipejavabackend.enums.IngredientMetricLevelEnum;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 食材管理控制器
 * <p>
 * 提供食材的完整 CRUD API 及辅助查询接口，遵循 RESTful 风格。
 * <p>
 * <b>接口概览</b>：
 * <ul>
 * <li>{@code GET  /api/ingredient/page} - 分页查询（含关键字 + 分类筛选）</li>
 * <li>{@code GET  /api/ingredient/query} - 多维度富查询（热量/GI/蛋白质/过敏原等）</li>
 * <li>{@code GET /api/ingredient/{id}} - 按 ID 查询详情</li>
 * <li>{@code GET  /api/ingredient/search} - 关键字远程搜索（最多20条，供下拉框使用）</li>
 * <li>{@code GET  /api/ingredient/categories} - 获取所有不重复分类列表</li>
 * <li>{@code POST /api/ingredient/add} - 新增食材</li>
 * <li>{@code PUT  /api/ingredient/update} - 修改食材</li>
 * <li>{@code DELETE /api/ingredient/delete/{id}} - 删除食材</li>
 * </ul>
 *
 * @author chenxu
 */
@Tag(name = "食材管理", description = "食材CRUD、分页查询、关键字搜索、分类列表")
@RestController
@RequestMapping("/ingredient")
@RequiredArgsConstructor
public class IngredientController {

    private final IIngredientService ingredientService;

    // =================== 查询接口 ===================

    /**
     * 分页查询食材列表
     * <p>
     * 支持关键字模糊搜索（按名称）和分类精确过滤，条件均可选，互不依赖。
     * 返回 MyBatis-Plus 标准分页对象，前端可直接读取 {@code records} 和 {@code total}。
     *
     * @param pageNo   当前页码，默认 1
     * @param pageSize 每页条数，默认 10
     * @param keyword  食材名称关键字（选填）
     * @param category 食材分类（选填）
     * @return 分页结果（records / total / pages / current / size）
     */
    @Operation(summary = "分页查询食材", description = "支持按名称关键字模糊搜索 + 按分类精确筛选，均可为空")
    @GetMapping("/page")
    public Result<IPage<IngredientBase>> page(
            @Parameter(description = "当前页码", example = "1") @RequestParam(defaultValue = "1") int pageNo,

            @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") int pageSize,

            @Parameter(description = "名称关键字（选填）", example = "西红") @RequestParam(required = false) String keyword,

            @Parameter(description = "食材分类（选填）", example = "蔬菜") @RequestParam(required = false) String category) {

        return Result.success(ingredientService.pageIngredients(pageNo, pageSize, keyword, category));
    }

    /**
     * 多维度富查询食材列表（增强版分页）
     * <p>
     * 在基础名称/分类筛选之上，新增支持：
     * <ul>
     * <li>热量范围（minKcal / maxKcal）- 减脂/增肌场景，单位 kcal/100g</li>
     * <li>GI 值上限（maxGiValue）- 传入70可筛出低 GI 食材（糖尿病参考）</li>
     * <li>蛋白质下限（minProtein）- 传入15 可筛出高蛋白食材（增肌场景）</li>
     * <li>过敏原标签包含（allergenTag）- 传入 PEANUT/SEAFOOD/LACTOSE/SOY/GLUTEN
     * 可查询包含该过敏原的食材</li>
     * </ul>
     * 所有参数均可选，不传则忽略该条件。
     *
     * @param pageNo      当前页码，默认 1
     * @param pageSize    每页条数，默认 10
     * @param keyword     食材名称关键字（选填）
     * @param category    食材分类（选填）
     * @param minKcal     热量下限 kcal/100g（选填）
     * @param maxKcal     热量上限 kcal/100g（选填）
     * @param maxGiValue  GI 值上限（选填）
     * @param minProtein  蛋白质下限 g/100g（选填）
     * @param allergenTag 过敏原标签（选填）
     * @return 分页结果
     */
    @Operation(summary = "多维度精确富查询食材 (面向B端/硬核级)", description = "支持所有底层营养数据的直接精确数值范围过滤，所有条件可选。")
    @GetMapping("/query")
    public Result<IPage<IngredientBase>> queryPage(
            @org.springdoc.core.annotations.ParameterObject IngredientQueryDTO query) {
        return Result.success(ingredientService.pageIngredientsByQuery(query));
    }

    /**
     * 多维度字典富查询食材列表（面向 C 端）
     */
    @Operation(summary = "多维度健康字典查询食材 (面向C端/消费者)", description = "支持通过健康字典枚举（如高蛋白、低脂）直接模糊查询")
    @GetMapping("/query-by-dict")
    public Result<IPage<IngredientBase>> queryPageByDict(
            @org.springdoc.core.annotations.ParameterObject com.chenxu.recipejavabackend.dto.IngredientDictQueryDTO query) {
        return Result.success(ingredientService.pageIngredientsByDictQuery(query));
    }

    /**
     * 按 ID 查询食材详情
     *
     * @param id 食材 ID
     * @return 食材完整信息（包含所有营养数据和 JSON 标签字段）
     */
    @Operation(summary = "查询食材详情", description = "按ID查询单条食材的完整信息")
    @GetMapping("/{id}")
    public Result<IngredientBase> getById(
            @Parameter(description = "食材ID", required = true) @PathVariable Long id) {

        IngredientBase ingredient = ingredientService.getById(id);
        if (ingredient == null) {
            return Result.error("食材不存在，ID: " + id);
        }
        return Result.success(ingredient);
    }

    /**
     * 关键字远程搜索食材
     * <p>
     * 专为前端录入食谱时的食材选择下拉框设计，返回最多 20 条精简结果，响应速度优先。
     *
     * @param keyword 搜索关键字（必填）
     * @return 匹配的食材列表（最多 20 条）
     */
    @Operation(summary = "关键字搜索食材", description = "供前端远程搜索下拉框使用，最多返回20条")
    @GetMapping("/search")
    public Result<List<IngredientBase>> search(
            @Parameter(description = "搜索关键字", required = true, example = "西红") @RequestParam String keyword) {

        return Result.success(ingredientService.searchByKeyword(keyword));
    }

    /**
     * 获取食材的推荐平替列表
     * <p>
     * 基于自身的 substitute_tags，检索具有相同特征的其它食材。
     *
     * @param id 食材 ID
     * @return 平替食材列表
     */
    @Operation(summary = "获取平替食材", description = "基于食材标签检索相似的平替推荐食材")
    @GetMapping("/substitutes/{id}")
    public Result<List<IngredientBase>> getSubstituteIngredients(
            @Parameter(description = "食材ID", required = true) @PathVariable Long id) {
        return Result.success(ingredientService.getSubstituteIngredients(id));
    }

    /**
     * 获取所有不重复的食材分类列表
     * <p>
     * 数据直接来源于 ingredient_base 表，与实际数据保持完全同步，
     * 适合作为管理后台分类筛选下拉框的数据源。
     *
     * @return 分类名称列表，如：["肉类", "蔬菜", "海鲜", "碳水", "调料"]
     */
    @Operation(summary = "获取所有食材分类", description = "获取ingredient_base表中所有不重复的分类，用于筛选下拉框")
    @GetMapping("/categories")
    public Result<List<String>> listCategories() {
        return Result.success(ingredientService.listCategories());
    }

    // =================== 字典与元数据枚举接口 ===================

    @Operation(summary = "获取食材健康限制性指标字典", description = "返回用于高级查询的高/中/低（如：高蛋白、低钠）的枚举及数值范围限制")
    @GetMapping("/metrics-dict")
    public Result<List<Map<String, Object>>> getMetricsDict() {
        List<Map<String, Object>> dictList = Arrays.stream(IngredientMetricLevelEnum.values())
                .map(e -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("code", e.getCode());
                    map.put("desc", e.getDesc());
                    map.put("min", e.getMin() != null ? e.getMin() : 0.0);
                    map.put("max", e.getMax() != null ? e.getMax() : 99999.0);
                    return map;
                })
                .collect(Collectors.toList());
        return Result.success(dictList);
    }

    // =================== 增删改接口 ===================

    /**
     * 新增食材
     * <p>
     * {@code @Valid} 触发 Bean Validation，不合法的请求被
     * {@link com.chenxu.recipejavabackend.exception.GlobalExceptionHandler}
     * 拦截并返回 400 错误信息，不会进入 Service 层。
     * Service 层还会额外校验名称全局唯一性。
     *
     * @param dto 新增请求体（name、category 必填；营养值不能为负数）
     * @return 操作成功响应
     */
    @Operation(summary = "新增食材", description = "name和category必填；营养值不能为负数；名称全局唯一")
    @PostMapping("/add")
    public Result<Void> add(@Valid @RequestBody IngredientAddDTO dto) {
        ingredientService.addIngredient(dto);
        return Result.success("新增成功", null);
    }

    /**
     * 修改食材信息
     * <p>
     * id 必填。名称唯一性校验会排除自身 ID，允许"名称不变"的更新操作正常通过。
     *
     * @param dto 修改请求体（id 必填，其余字段同新增）
     * @return 操作成功响应
     */
    @Operation(summary = "修改食材", description = "id必填；名称唯一性校验排除自身ID，支持名称不变的更新")
    @PutMapping("/update")
    public Result<Void> update(@Valid @RequestBody IngredientUpdateDTO dto) {
        ingredientService.updateIngredient(dto);
        return Result.success("修改成功", null);
    }

    /**
     * 删除食材
     * <p>
     * 硬删除（物理删除）。删除前会校验食材是否存在，不存在则返回 400 而非静默成功。
     *
     * @param id 食材 ID
     * @return 操作成功响应
     */
    @Operation(summary = "删除食材", description = "按ID删除食材，删除前校验存在性")
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(
            @Parameter(description = "食材ID", required = true) @PathVariable Long id) {

        ingredientService.deleteIngredient(id);
        return Result.success("删除成功", null);
    }
}
