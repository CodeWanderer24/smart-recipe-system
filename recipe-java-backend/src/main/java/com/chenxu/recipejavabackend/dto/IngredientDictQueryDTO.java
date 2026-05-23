package com.chenxu.recipejavabackend.dto;

import com.chenxu.recipejavabackend.enums.IngredientMetricLevelEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 食材枚举字典富查询 DTO
 * <p>
 * 专为 C 端设计的高级查询入参，将专业的蛋白质/脂肪数值范围转化为对用户友好
 * 的（高/中/低）枚举档次选项进行过滤。
 *
 * @author chenxu
 */
@Data
@Schema(name = "IngredientDictQueryDTO", description = "基于健康枚举字典的食材列表高级查询参数")
public class IngredientDictQueryDTO {

    // =================== 分页参数 ===================

    @Schema(description = "当前页码", defaultValue = "1", example = "1")
    private int pageNo = 1;

    @Schema(description = "每页条数", defaultValue = "10", example = "10")
    private int pageSize = 10;

    // =================== 基础查询维度 ===================

    @Schema(description = "名称关键字（LIKE 模糊搜索）", example = "西红")
    private String keyword;

    @Schema(description = "食材分类（精确匹配）", example = "蔬菜")
    private String category;

    @Schema(description = "过敏原标签（精确包含，如 PEANUT/SEAFOOD）", example = "PEANUT")
    private String allergenTag;

    @Schema(description = "宗教/素食特膳标签（如 VEGAN/HALAL）", example = "VEGAN")
    private String religiousTag;

    // =================== 高级词典约束范围查询 (高/中/低) ===================

    @Schema(description = "蛋白质档次 (PROTEIN_HIGH, PROTEIN_MEDIUM, PROTEIN_LOW)")
    private IngredientMetricLevelEnum proteinLevel;

    @Schema(description = "脂肪档次 (FAT_HIGH, FAT_MEDIUM, FAT_LOW)")
    private IngredientMetricLevelEnum fatLevel;

    @Schema(description = "钠含量档次 (SODIUM_HIGH, SODIUM_MEDIUM, SODIUM_LOW)")
    private IngredientMetricLevelEnum sodiumLevel;

    @Schema(description = "GI 升糖指数档次 (GI_HIGH, GI_MEDIUM, GI_LOW)")
    private IngredientMetricLevelEnum giLevel;

}
