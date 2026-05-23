package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "饮食打卡请求")
public class CheckinDTO {

    @Schema(description = "餐别（1:早餐，2:午餐，3:晚餐，4:加餐）")
    private Integer mealType;

    @Schema(description = "关联食谱ID")
    private Long recipeId;

    @Schema(description = "摄入份量（1.0:全吃，0.5:吃一半）")
    private BigDecimal intakePortion;
}