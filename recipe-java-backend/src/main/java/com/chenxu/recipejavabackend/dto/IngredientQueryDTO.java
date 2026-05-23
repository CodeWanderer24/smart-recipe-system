package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 食材分页查询条件封装 DTO
 * <p>
 * 将分页参数与多个查询维度统一封装，Controller 层以 GET Query Param 方式接收，
 * 所有字段均为可选，不传则忽略该条件（动态 SQL）。
 * <p>
 * <b>支持的查询维度：</b>
 * <ul>
 * <li>名称模糊搜索（keyword）</li>
 * <li>分类精确匹配（category）</li>
 * <li>热量范围过滤（minKcal / maxKcal，单位 : kcal/100g）</li>
 * <li>GI 值上限过滤（maxGiValue，≤ 70 可筛出低GI食材）</li>
 * <li>蛋白质下限过滤（minProtein，增肌/高蛋白场景）</li>
 * <li>过敏原标签筛选（allergenTag，如 PEANUT / SEAFOOD / LACTOSE / SOY / GLUTEN）</li>
 * </ul>
 *
 * @author chenxu
 */
@Data
@Schema(name = "IngredientQueryDTO", description = "食材多维度分页查询条件")
public class IngredientQueryDTO {

    // =================== 分页参数 ===================

    /**
     * 当前页码，默认 1
     */
    @Schema(description = "当前页码", defaultValue = "1", example = "1")
    private int pageNo = 1;

    /**
     * 每页条数，默认 10
     */
    @Schema(description = "每页条数", defaultValue = "10", example = "10")
    private int pageSize = 10;

    // =================== 查询维度 ===================

    /**
     * 食材名称关键字（模糊匹配，可选）
     * 例：传入 "西红" 可匹配 "西红柿"
     */
    @Schema(description = "名称关键字（LIKE 模糊搜索）", example = "西红")
    private String keyword;

    /**
     * 食材分类，精确匹配（可选）
     * 可选值：肉类、蔬菜、海鲜、碳水、调料、水果……
     */
    @Schema(description = "食材分类（精确匹配）", example = "蔬菜")
    private String category;

    /**
     * 每100g热量下限（kcal，可选）
     * 例：传入 50 则只查热量 ≥ 50 kcal 的食材
     */
    @Schema(description = "热量下限（每100g，kcal）", example = "50")
    private BigDecimal minKcal;

    /**
     * 每100g热量上限（kcal，可选）
     * 例：传入 200 则只查热量 ≤ 200 kcal 的食材（低热量食材）
     */
    @Schema(description = "热量上限（每100g，kcal）", example = "200")
    private BigDecimal maxKcal;

    /**
     * GI 值上限（可选）
     * 传入 70 则筛出 GI ≤ 70 的食材（低/中GI食材，适合糖尿病参考）
     */
    @Schema(description = "GI值上限，如传70则查低GI食材", example = "70")
    private BigDecimal maxGiValue;

    /**
     * 每100g蛋白质含量下限（g，可选）
     * 传入 15 则筛出高蛋白食材，适合增肌场景
     */
    @Schema(description = "蛋白质下限（每100g，g）", example = "15")
    private BigDecimal minProtein;

    /**
     * 过敏原标签筛选（单选，可选）
     */
    @Schema(description = "过敏原标签（精确包含，如 PEANUT/SEAFOOD/LACTOSE/SOY/GLUTEN）", example = "PEANUT")
    private String allergenTag;

    /**
     * 宗教信仰标签筛选（单选，可选）
     */
    @Schema(description = "宗教/素食特膳标签（如 VEGAN/HALAL）", example = "VEGAN")
    private String religiousTag;

    // =================== 扩展的精确数值过滤 ===================

    /**
     * 最大蛋白质含量 (g/100g)
     */
    @Schema(description = "蛋白质上限（每100g，g）", example = "100")
    private BigDecimal maxProtein;

    /**
     * 最小脂肪含量 (g/100g)
     */
    @Schema(description = "脂肪下限（每100g，g）", example = "0")
    private BigDecimal minFat;

    /**
     * 最大脂肪含量 (g/100g)
     */
    @Schema(description = "脂肪上限（每100g，g）", example = "3")
    private BigDecimal maxFat;

    /**
     * 最小碳水含量 (g/100g)
     */
    @Schema(description = "碳水下限（每100g，g）", example = "0")
    private BigDecimal minCarbs;

    /**
     * 最大碳水含量 (g/100g)
     */
    @Schema(description = "碳水上限（每100g，g）", example = "20")
    private BigDecimal maxCarbs;

    /**
     * 最小钠含量 (mg/100g)
     */
    @Schema(description = "钠下限（每100g，mg）", example = "0")
    private BigDecimal minSodium;

    /**
     * 最大钠含量 (mg/100g)
     */
    @Schema(description = "钠上限（每100g，mg）", example = "120")
    private BigDecimal maxSodium;

    /**
     * 最小嘌呤含量 (mg/100g)
     */
    @Schema(description = "嘌呤下限（每100g，mg）", example = "0")
    private BigDecimal minPurine;

    /**
     * 最大嘌呤含量 (mg/100g)
     */
    @Schema(description = "嘌呤上限（每100g，mg）", example = "50")
    private BigDecimal maxPurine;

    /**
     * 最小 GI 升糖指数
     */
    @Schema(description = "GI值下限", example = "0")
    private BigDecimal minGiValue;

}
