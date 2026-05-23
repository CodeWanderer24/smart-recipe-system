package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 修改食材请求 DTO
 * <p>
 * 在 {@link IngredientAddDTO} 基础上增加必填的 {@code id} 字段，
 * Service 层将使用 {@code id} 排除自身进行名称唯一性校验。
 *
 * @author chenxu
 * @see IngredientAddDTO
 */
@Data
@Schema(name = "IngredientUpdateDTO", description = "修改食材请求体")
public class IngredientUpdateDTO {

    /**
     * 被修改的食材 ID（必填）
     */
    @Schema(description = "食材ID（必填）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "食材ID不能为空")
    private Long id;

    /**
     * 食材名称（唯一）
     */
    @Schema(description = "食材名称（唯一）", example = "西红柿")
    @NotBlank(message = "食材名称不能为空")
    @Size(max = 50, message = "食材名称不能超过50个字符")
    private String name;

    /**
     * 食材分类
     */
    @Schema(description = "食材分类", example = "蔬菜")
    @NotBlank(message = "食材分类不能为空")
    private String category;

    /**
     * 每100g热量（kcal）
     */
    @Schema(description = "每100g热量（kcal）", example = "19.9")
    @DecimalMin(value = "0.0", message = "热量不能为负数")
    private BigDecimal energyKcal;

    /**
     * 每100g蛋白质（g）
     */
    @Schema(description = "每100g蛋白质（g）")
    @DecimalMin(value = "0.0", message = "蛋白质含量不能为负数")
    private BigDecimal proteinG;

    /**
     * 每100g脂肪（g）
     */
    @Schema(description = "每100g脂肪（g）")
    @DecimalMin(value = "0.0", message = "脂肪含量不能为负数")
    private BigDecimal fatG;

    /**
     * 每100g碳水化合物（g）
     */
    @Schema(description = "每100g碳水化合物（g）")
    @DecimalMin(value = "0.0", message = "碳水化合物含量不能为负数")
    private BigDecimal carbsG;

    /**
     * 每100g钠含量（mg）
     */
    @Schema(description = "每100g钠含量（mg）")
    @DecimalMin(value = "0.0", message = "钠含量不能为负数")
    private BigDecimal sodiumMg;

    /**
     * 每100g嘌呤含量（mg）
     */
    @Schema(description = "每100g嘌呤含量（mg）")
    @DecimalMin(value = "0.0", message = "嘌呤含量不能为负数")
    private BigDecimal purineMg;

    /**
     * 升糖指数（GI值）
     */
    @Schema(description = "升糖指数（GI值）")
    @DecimalMin(value = "0.0", message = "GI值不能为负数")
    private BigDecimal giValue;

    /**
     * 过敏原标签列表（JSON 数组）
     */
    @Schema(description = "过敏原标签", example = "[\"SEAFOOD\"]")
    private List<String> allergenTags;

    /**
     * 宗教禁忌标签列表（JSON 数组）
     */
    @Schema(description = "宗教禁忌标签")
    private List<String> religiousTags;

    /**
     * 智能替换标签列表（JSON 数组）
     */
    @Schema(description = "智能替换依据标签")
    private List<String> substituteTags;
}
