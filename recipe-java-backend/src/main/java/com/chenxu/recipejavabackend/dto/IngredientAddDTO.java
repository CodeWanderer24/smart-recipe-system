package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 新增食材请求 DTO
 * <p>
 * 使用 {@code @Valid} 注解配合 Bean Validation 实现参数前置校验，
 * 避免非法数据进入 Service 层：
 * <ul>
 * <li>{@code @NotBlank} 确保名称、分类非空</li>
 * <li>{@code @DecimalMin("0.0")} 确保营养数值不为负数</li>
 * </ul>
 *
 * @author chenxu
 */
@Data
@Schema(name = "IngredientAddDTO", description = "新增食材请求体")
public class IngredientAddDTO {

    /**
     * 食材名称（唯一），如：西红柿、猪里脊
     */
    @Schema(description = "食材名称（唯一）", example = "西红柿", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "食材名称不能为空")
    @Size(max = 50, message = "食材名称不能超过50个字符")
    private String name;

    /**
     * 食材分类，如：肉类、蔬菜、海鲜、碳水、调料
     */
    @Schema(description = "食材分类", example = "蔬菜", requiredMode = Schema.RequiredMode.REQUIRED)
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
    @Schema(description = "每100g蛋白质（g）", example = "0.9")
    @DecimalMin(value = "0.0", message = "蛋白质含量不能为负数")
    private BigDecimal proteinG;

    /**
     * 每100g脂肪（g）
     */
    @Schema(description = "每100g脂肪（g）", example = "0.2")
    @DecimalMin(value = "0.0", message = "脂肪含量不能为负数")
    private BigDecimal fatG;

    /**
     * 每100g碳水化合物（g）
     */
    @Schema(description = "每100g碳水化合物（g）", example = "3.9")
    @DecimalMin(value = "0.0", message = "碳水化合物含量不能为负数")
    private BigDecimal carbsG;

    /**
     * 每100g钠含量（mg）
     */
    @Schema(description = "每100g钠含量（mg）", example = "5.0")
    @DecimalMin(value = "0.0", message = "钠含量不能为负数")
    private BigDecimal sodiumMg;

    /**
     * 每100g嘌呤含量（mg）
     */
    @Schema(description = "每100g嘌呤含量（mg）", example = "0.0")
    @DecimalMin(value = "0.0", message = "嘌呤含量不能为负数")
    private BigDecimal purineMg;

    /**
     * 升糖指数（GI值）
     */
    @Schema(description = "升糖指数（GI值）", example = "15.0")
    @DecimalMin(value = "0.0", message = "GI值不能为负数")
    private BigDecimal giValue;

    /**
     * 过敏原标签列表（JSON 数组），可选值：PEANUT / SEAFOOD / LACTOSE / SOY / GLUTEN
     */
    @Schema(description = "过敏原标签", example = "[\"SEAFOOD\"]")
    private List<String> allergenTags;

    /**
     * 宗教禁忌标签列表（JSON 数组），可选值：PORK / MEAT
     */
    @Schema(description = "宗教禁忌标签", example = "[\"PORK\"]")
    private List<String> religiousTags;

    /**
     * 智能替换标签列表（JSON 数组），如：["高蛋白", "白肉"]
     */
    @Schema(description = "智能替换依据标签", example = "[\"高蛋白\", \"白肉\"]")
    private List<String> substituteTags;
}
