package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 修改食谱请求 DTO
 * <p>
 * 在 {@link RecipeSaveDTO} 所有字段基础上增加必填的 {@code id}。
 * 修改策略：食材列表采用「先删后存」，即先删除所有旧关联，再重新批量插入新列表，
 * 确保关联数据绝对同步且自动触发营养重算。
 *
 * @author chenxu
 */
@Data
@Schema(name = "RecipeUpdateDTO", description = "修改食谱请求体")
public class RecipeUpdateDTO {

    /**
     * 被修改的食谱 ID（必填）
     */
    @Schema(description = "食谱ID（必填）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "食谱ID不能为空")
    private Long id;

    @Schema(description = "食谱名称", example = "番茄炒蛋")
    @NotBlank(message = "食谱名称不能为空")
    @Size(max = 100, message = "食谱名称不能超过100个字符")
    private String recipeName;

    @Schema(description = "封面图URL")
    private String coverUrl;

    @Schema(description = "菜系类型", example = "CANTONESE")
    private String cuisineType;

    @Schema(description = "辣度（0:不辣 ~ 3:重辣）")
    @jakarta.validation.constraints.Min(value = 0, message = "辣度不能小于0")
    @jakarta.validation.constraints.Max(value = 3, message = "辣度不能大于3")
    private Integer spicinessLevel;

    @Schema(description = "甜度（1:极淡 ~ 5:重甜）")
    @jakarta.validation.constraints.Min(value = 1, message = "甜度不能小于1")
    @jakarta.validation.constraints.Max(value = 5, message = "甜度不能大于5")
    private Integer sweetnessLevel;

    @Schema(description = "咸度（1:清淡 ~ 5:重口）")
    @jakarta.validation.constraints.Min(value = 1, message = "咸度不能小于1")
    @jakarta.validation.constraints.Max(value = 5, message = "咸度不能大于5")
    private Integer saltinessLevel;

    @Schema(description = "所需厨房硬件")
    private String reqAppliance;

    @Schema(description = "总烹饪耗时（分钟）")
    @jakarta.validation.constraints.Min(value = 1, message = "烹饪耗时至少1分钟")
    private Integer prepTimeMin;

    @Schema(description = "适合的特殊阶段（JSON数组）")
    private List<String> suitSpecialStage;

    @Schema(description = "烹饪难度（1:简单，2:中等，3:困难）")
    @jakarta.validation.constraints.Min(value = 1, message = "难度不能小于1")
    @jakarta.validation.constraints.Max(value = 3, message = "难度不能大于3")
    private Integer difficulty;

    @Schema(description = "烹饪步骤（JSON数组）")
    private List<Object> cookingSteps;

    /**
     * 新食材用量列表（必填，至少1种；执行时先删除所有旧关联再重新存入）
     */
    @Schema(description = "食材用量列表（至少1项，将替换全部旧数据）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "至少需要填写1种食材")
    @Valid
    private List<RecipeIngredientItemDTO> ingredientList;
}
