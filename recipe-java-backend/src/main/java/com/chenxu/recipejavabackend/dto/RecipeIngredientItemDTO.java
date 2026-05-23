package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 食谱食材用量条目 DTO（嵌套于 {@link RecipeSaveDTO} 中）
 * <p>
 * 代表一道食谱中的一种食材及其用量信息，是营养计算引擎的输入单元。
 * 当 Service 层遍历此列表时，会查询 {@code ingredient_base} 表获取每100g营养值，
 * 再乘以 {@code amountG / 100.0} 得到本食材的实际营养贡献。
 *
 * @author chenxu
 */
@Data
@Schema(name = "RecipeIngredientItemDTO", description = "食谱食材用量条目")
public class RecipeIngredientItemDTO {

    /**
     * 食材ID（关联 ingredient_base.id，必填）
     */
    @Schema(description = "食材ID（关联 ingredient_base）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "食材ID不能为空")
    private Long ingredientId;

    /**
     * 所需克数（必填，用于按比例计算营养贡献值）
     */
    @Schema(description = "所需克数（g）", example = "150", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "食材克数不能为空")
    @Min(value = 1, message = "克数必须大于0")
    private Integer amountG;

    /**
     * 食材处理方式，如：切丁、切片、剁碎（选填，增强烹饪导航体验）
     */
    @Schema(description = "食材处理方式（选填）", example = "切丁")
    private String processMethod;

    /**
     * 是否允许智能替换（默认1=允许；调料类通常设0=禁止）
     */
    @Schema(description = "是否允许智能替换（0:禁止，1:允许），默认1", example = "1")
    private Integer isSubstitutable = 1;
}
