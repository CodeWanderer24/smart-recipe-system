package com.chenxu.recipejavabackend.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "SubstituteResponseDTO", description = "食谱替换响应DTO")
public class SubstituteResponseDTO {

    @Schema(description = "原食谱")
    private AIRecommendResponseDTO.RecipeDetailDTO originalRecipe;

    @Schema(description = "替代食谱")
    private AIRecommendResponseDTO.RecipeDetailDTO substituteRecipe;

    @Schema(description = "替换理由")
    private String reason;
}
