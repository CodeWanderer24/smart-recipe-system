package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 新增食谱请求 DTO
 * <p>
 * 包含 {@code recipe} 主表所有字段 + 食材用量列表。
 * 系统自动计算的字段（如 {@code totalKcal}、{@code isHighSodium}）
 * 无需前端传入，由营养计算引擎回写。
 *
 * @author chenxu
 */
@Data
@Schema(name = "RecipeSaveDTO", description = "新增食谱请求体")
public class RecipeSaveDTO {

    // =============== 食谱主表字段 ===============

    /**
     * 食谱名称（必填）
     */
    @Schema(description = "食谱名称", example = "番茄炒蛋", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "食谱名称不能为空")
    @Size(max = 100, message = "食谱名称不能超过100个字符")
    private String recipeName;

    /**
     * 封面图 URL（通过 {@code POST /api/common/upload} 上传后获得）
     */
    @Schema(description = "封面图URL（通过上传接口获得）", example = "http://localhost:9000/recipe-images/uuid.jpg")
    private String coverUrl;

    /**
     * 菜系类型：SICHUAN / CANTONESE / ZHEJIANG / NORTHERN / WESTERN
     */
    @Schema(description = "菜系类型", example = "CANTONESE")
    private String cuisineType;

    /**
     * 辣度：0=不辣，1=微辣，2=中辣，3=重辣
     */
    @Schema(description = "辣度（0:不辣 ~ 3:重辣）", example = "0")
    @jakarta.validation.constraints.Min(value = 0, message = "辣度不能小于0")
    @jakarta.validation.constraints.Max(value = 3, message = "辣度不能大于3")
    private Integer spicinessLevel;

    /**
     * 甜度：1=极淡 ~ 5=重甜
     */
    @Schema(description = "甜度（1:极淡 ~ 5:重甜）", example = "2")
    @jakarta.validation.constraints.Min(value = 1, message = "甜度不能小于1")
    @jakarta.validation.constraints.Max(value = 5, message = "甜度不能大于5")
    private Integer sweetnessLevel;

    /**
     * 咸度：1=清淡 ~ 5=重口
     */
    @Schema(description = "咸度（1:清淡 ~ 5:重口）", example = "2")
    @jakarta.validation.constraints.Min(value = 1, message = "咸度不能小于1")
    @jakarta.validation.constraints.Max(value = 5, message = "咸度不能大于5")
    private Integer saltinessLevel;

    /**
     * 所需厨房硬件：OVEN / AIR_FRYER / MICROWAVE，null表示无特殊要求
     */
    @Schema(description = "所需厨房硬件，null表示普通炉灶即可", example = "null")
    private String reqAppliance;

    /**
     * 总烹饪耗时（分钟）
     */
    @Schema(description = "总烹饪耗时（分钟）", example = "20")
    @jakarta.validation.constraints.Min(value = 1, message = "烹饪耗时至少1分钟")
    private Integer prepTimeMin;

    /**
     * 适合的特殊生理阶段（JSON 数组）：PREGNANCY / BREASTFEEDING / TEENAGER
     */
    @Schema(description = "适合的特殊阶段（JSON数组）", example = "[\"PREGNANCY\"]")
    private List<String> suitSpecialStage;

    /**
     * 烹饪难度：1=简单，2=中等，3=困难
     */
    @Schema(description = "烹饪难度（1:简单，2:中等，3:困难）", example = "1")
    @jakarta.validation.constraints.Min(value = 1, message = "难度不能小于1")
    @jakarta.validation.constraints.Max(value = 3, message = "难度不能大于3")
    private Integer difficulty;

    /**
     * 详细烹饪步骤（JSON 数组）
     * 格式：[{"step":1,"desc":"热锅冷油","img_url":"...","timer_sec":30}]
     */
    @Schema(description = "烹饪步骤（JSON数组）")
    private List<Object> cookingSteps;

    // =============== 关联食材列表（必填，至少1种食材）===============

    /**
     * 食材用量列表（至少包含1种食材）。
     * 系统将遍历此列表查询 ingredient_base 表，自动计算总热量等营养数据。
     */
    @Schema(description = "食材用量列表（至少1项）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "至少需要填写1种食材")
    @Valid
    private List<RecipeIngredientItemDTO> ingredientList;
}
