package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 保存食谱计划请求DTO
 *
 * @author chenxu
 */
@Data
@Accessors(chain = true)
@Schema(description = "保存食谱计划请求")
public class DietPlanSaveDTO {

    @Schema(description = "餐别类型（1:早餐, 2:午餐, 3:晚餐）")
    private Integer mealType;

    @Schema(description = "食谱ID列表")
    private List<Long> recipeIds;

    @Schema(description = "当餐总热量预估（kcal）")
    private Integer totalKcal;
}
