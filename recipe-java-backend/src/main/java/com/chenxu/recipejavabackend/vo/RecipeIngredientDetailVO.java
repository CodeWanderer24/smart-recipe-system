package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 食谱详情中的食材条目 VO（View Object）
 * <p>
 * 融合了 {@code recipe_ingredient_rel}（用量信息）和
 * {@code ingredient_base}（营养原数据）两张表的数据，
 * 并预计算出本食材在此食谱中的实际营养贡献值。
 * <p>
 * <b>计算公式</b>：绝对营养值 = 每100g营养值 × (amountG / 100.0)
 *
 * @author chenxu
 */
@Data
@Schema(name = "RecipeIngredientDetailVO", description = "食谱食材详情（含营养贡献值）")
public class RecipeIngredientDetailVO {

    // =========== 来自 recipe_ingredient_rel（用量信息）===========

    @Schema(description = "关联记录ID")
    private Long relId;

    @Schema(description = "食材ID")
    private Long ingredientId;

    @Schema(description = "所需克数（g）")
    private Integer amountG;

    @Schema(description = "食材处理方式，如：切丁、切片")
    private String processMethod;

    @Schema(description = "是否允许智能替换（0:否，1:是）")
    private Integer isSubstitutable;

    // =========== 来自 ingredient_base（食材原始信息）===========

    @Schema(description = "食材名称")
    private String ingredientName;

    @Schema(description = "食材分类")
    private String ingredientCategory;

    @Schema(description = "每100g热量（kcal）")
    private BigDecimal energyKcal;

    @Schema(description = "每100g蛋白质（g）")
    private BigDecimal proteinG;

    @Schema(description = "每100g脂肪（g）")
    private BigDecimal fatG;

    @Schema(description = "每100g碳水化合物（g）")
    private BigDecimal carbsG;

    @Schema(description = "每100g钠含量（mg）")
    private BigDecimal sodiumMg;

    @Schema(description = "每100g嘌呤含量（mg）")
    private BigDecimal purineMg;

    @Schema(description = "升糖指数（GI值）")
    private BigDecimal giValue;

    @Schema(description = "过敏原标签")
    private List<String> allergenTags;

    @Schema(description = "宗教禁忌标签")
    private List<String> religiousTags;

    // =========== 计算后的实际营养贡献值（本食材在此食谱中的量）===========

    @Schema(description = "本食材贡献的热量（kcal）= energyKcal × amountG/100")
    private BigDecimal contributedKcal;

    @Schema(description = "本食材贡献的蛋白质（g）")
    private BigDecimal contributedProteinG;

    @Schema(description = "本食材贡献的脂肪（g）")
    private BigDecimal contributedFatG;

    @Schema(description = "本食材贡献的碳水（g）")
    private BigDecimal contributedCarbsG;

    @Schema(description = "本食材贡献的钠（mg）")
    private BigDecimal contributedSodiumMg;

    @Schema(description = "本食材贡献的嘌呤（mg）")
    private BigDecimal contributedPurineMg;

    /**
     * 根据已设置的 amountG 和营养原始值，计算本食材的实际营养贡献。
     * <p>
     * 由 {@code RecipeServiceImpl} 在组装 VO 时调用，统一触发计算，
     * 保证 VO 数据的完整性和一致性。
     */
    public void calculateContributions() {
        if (amountG == null || amountG <= 0) {
            return;
        }
        BigDecimal ratio = BigDecimal.valueOf(amountG).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        this.contributedKcal = calcOrNull(energyKcal, ratio);
        this.contributedProteinG = calcOrNull(proteinG, ratio);
        this.contributedFatG = calcOrNull(fatG, ratio);
        this.contributedCarbsG = calcOrNull(carbsG, ratio);
        this.contributedSodiumMg = calcOrNull(sodiumMg, ratio);
        this.contributedPurineMg = calcOrNull(purineMg, ratio);
    }

    private BigDecimal calcOrNull(BigDecimal base, BigDecimal ratio) {
        return base != null ? base.multiply(ratio).setScale(2, RoundingMode.HALF_UP) : null;
    }
}
