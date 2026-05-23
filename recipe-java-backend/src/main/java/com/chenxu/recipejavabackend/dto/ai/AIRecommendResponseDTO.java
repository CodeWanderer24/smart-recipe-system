package com.chenxu.recipejavabackend.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AIRecommendResponseDTO", description = "AI推荐响应DTO")
public class AIRecommendResponseDTO {

    @Schema(description = "模式A基底食谱")
    private RecipeDetailDTO modeABase;

    @Schema(description = "模式A外挂食谱，key为成员角色名")
    private java.util.Map<String, RecipeDetailDTO> modeAAddons;

    @Schema(description = "模式B食谱列表（含预警）")
    private List<RecipeWithWarningDTO> modeBRecipes;

    @Schema(description = "全屋预警信息")
    private List<WarningDTO> allWarnings;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecipeDetailDTO {
        private Long recipeId;
        private String recipeName;
        private String coverUrl;
        private String cuisineType;
        private Integer spicinessLevel;
        private Integer sweetnessLevel;
        private Integer saltinessLevel;
        private String reqAppliance;
        private Integer prepTimeMin;
        private Integer difficulty;
        private Integer totalKcal;
        private Integer isHighSodium;
        private Integer isHighGi;
        private List<Object> cookingSteps;
        @com.fasterxml.jackson.annotation.JsonProperty("ingredientList")
        private List<IngredientDTO> ingredients;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IngredientDTO {
        private Long ingredientId;
        private String name;
        private Integer amountG;
        private String category;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecipeWithWarningDTO {
        private RecipeDetailDTO recipe;
        private List<WarningDTO> warnings;
        private Double score;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WarningDTO {
        private Long memberId;
        private String roleName;
        private String color;
        private String reason;
    }
}
