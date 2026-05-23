package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * 食谱完整详情 VO（View Object）
 * <p>
 * 由三张表数据组装而来：
 * <ol>
 * <li>{@code recipe} 主表 — 基础信息、口味评分、烹饪步骤</li>
 * <li>{@code recipe_ingredient_rel} — 食材用量关联</li>
 * <li>{@code ingredient_base} — 食材营养原数据</li>
 * </ol>
 * <p>
 * <b>汇总营养面板说明</b>：
 * <ul>
 * <li>{@code totalKcal}：总热量，同步存入 recipe 表 total_kcal 字段（用于快速筛选）</li>
 * <li>{@code isHighSodium}：钠 > 2000mg → 1，同步存入 recipe 表（高血压患者快速过滤）</li>
 * <li>{@code isHighGi}：任意食材 GI > 70 → 1，同步存入 recipe 表（糖尿病患者快速过滤）</li>
 * <li>{@code allergenSet}：所有食材过敏原标签的并集，仅 VO 展示，不存数据库</li>
 * </ul>
 *
 * @author chenxu
 */
@Data
@Schema(name = "RecipeDetailVO", description = "食谱完整详情（含三表联查数据和营养汇总面板）")
public class RecipeDetailVO {

    // =========== Recipe 主表字段 ===========

    @Schema(description = "食谱ID")
    private Long id;

    @Schema(description = "食谱名称")
    private String recipeName;

    /**
     * 封面图 URL（直接来自 recipe.cover_url）。
     * 若该字段为 null 或空串，前端显示默认占位图。
     */
    @Schema(description = "封面图URL，为null则表示无封面")
    private String coverUrl;

    @Schema(description = "菜系类型，如：SICHUAN、CANTONESE")
    private String cuisineType;

    @Schema(description = "辣度（0:不辣 ~ 3:重辣）")
    private Integer spicinessLevel;

    @Schema(description = "甜度（1:极淡 ~ 5:重甜）")
    private Integer sweetnessLevel;

    @Schema(description = "咸度（1:清淡 ~ 5:重口）")
    private Integer saltinessLevel;

    @Schema(description = "所需厨房硬件")
    private String reqAppliance;

    @Schema(description = "总烹饪耗时（分钟）")
    private Integer prepTimeMin;

    @Schema(description = "适合的特殊生理阶段（JSON数组）")
    private List<String> suitSpecialStage;

    @Schema(description = "烹饪难度（1:简单，2:中等，3:困难）")
    private Integer difficulty;

    @Schema(description = "详细烹饪步骤（JSON数组）")
    private List<Object> cookingSteps;

    // =========== 食材详情列表 ===========

    /**
     * 食材详情列表（每项含本食材贡献的绝对营养值，见 {@link RecipeIngredientDetailVO}）
     */
    @Schema(description = "食材详情列表（含各食材营养贡献）")
    private List<RecipeIngredientDetailVO> ingredientList;

    // =========== 汇总营养面板（由 Service 层计算后填入）===========

    @Schema(description = "整道菜总热量（kcal）")
    private Integer totalKcal;

    @Schema(description = "整道菜总蛋白质（g）")
    private BigDecimal totalProteinG;

    @Schema(description = "整道菜总脂肪（g）")
    private BigDecimal totalFatG;

    @Schema(description = "整道菜总碳水（g）")
    private BigDecimal totalCarbsG;

    @Schema(description = "整道菜总钠（mg）；>2000mg 为高钠")
    private BigDecimal totalSodiumMg;

    @Schema(description = "整道菜总嘌呤（mg）；>150mg 为高嘌呤，痛风患者需注意")
    private BigDecimal totalPurineMg;

    @Schema(description = "食材中最高 GI 值；>70 为高GI")
    private BigDecimal maxGiValue;

    @Schema(description = "是否高钠（0:否，1:是）")
    private Integer isHighSodium;

    @Schema(description = "是否高GI（0:否，1:是）")
    private Integer isHighGi;

    @Schema(description = "状态（0:下架/草稿，1:上架）")
    private Integer status;

    @Schema(description = "浏览量")
    private Integer viewCount;

    @Schema(description = "收藏量")
    private Integer collectCount;

    @Schema(description = "平均评分")
    private BigDecimal ratingScore;

    /**
     * 所有食材过敏原标签的并集（Set 去重），如：{"PEANUT", "SEAFOOD"}。
     * 供推荐算法与用户个人过敏原设置交集匹配使用。
     */
    @Schema(description = "过敏原并集（所有食材过敏原标签的去重合并）")
    private Set<String> allergenSet;

    // =========== 新增：供前端展示的 AI 红绿灯预警 ===========
    @Schema(description = "AI智能预警标签（红绿灯）")
    private List<Object> warningTags; // 接收 Python 返回的 warnings 数组
}
