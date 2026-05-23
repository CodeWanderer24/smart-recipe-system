package com.chenxu.recipejavabackend.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AIRecommendRequestDTO", description = "AI推荐请求DTO")
public class AIRecommendRequestDTO {

    @Schema(description = "家庭ID", required = true, example = "1")
    private Long familyId;

    @Schema(description = "餐别: 1=早餐, 2=午餐, 3=晚餐, 4=加餐", example = "3")
    @Builder.Default
    private Integer mealType = 3;

    @Schema(description = "目标菜品数量", example = "3")
    @Builder.Default
    private Integer targetCount = 3;

    @Schema(description = "模式: A=基底+外挂模式, B=传统合餐模式", example = "B")
    @Builder.Default
    private String mode = "B";

    @Schema(description = "家庭成员画像列表（Push模式核心数据）")
    private List<MemberProfileDTO> members;

    @Schema(description = "厨房设备列表")
    private List<String> kitchenAppliances;

    @Schema(description = "动态权重配置（上下文感知推荐）")
    private WeightsDTO weights;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(name = "MemberProfileDTO", description = "家庭成员画像DTO")
    public static class MemberProfileDTO {

        @Schema(description = "成员ID")
        private Long memberId;

        @Schema(description = "成员称呼")
        private String roleName;

        @Schema(description = "性别（1:男，0:女）")
        private Integer gender;

        @Schema(description = "身高（cm）")
        private BigDecimal height;

        @Schema(description = "体重（kg）")
        private BigDecimal weight;

        @Schema(description = "日常活动强度")
        private Integer activityLevel;

        @Schema(description = "特殊生理阶段")
        private Integer specialStage;

        @Schema(description = "核心健康目标")
        private List<String> healthGoals;

        @Schema(description = "慢性病史")
        private List<String> chronicDiseases;

        @Schema(description = "过敏原")
        private List<String> allergens;

        @Schema(description = "宗教/饮食信仰")
        private String religiousDiet;

        @Schema(description = "菜系偏好")
        private List<String> cuisinePrefs;

        @Schema(description = "辣度偏好")
        private Integer spicinessLevel;

        @Schema(description = "甜度偏好")
        private Integer sweetnessLevel;

        @Schema(description = "咸度偏好")
        private Integer saltinessLevel;

        @Schema(description = "挑食清单")
        private List<String> pickyEatingList;

        @Schema(description = "近期空腹血糖")
        private BigDecimal latestFbg;

        @Schema(description = "近期收缩压")
        private Integer latestSbp;

        @Schema(description = "近期舒张压")
        private Integer latestDbp;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(name = "WeightsDTO", description = "动态权重配置DTO")
    public static class WeightsDTO {

        @Schema(description = "口味相似度权重（默认0.4）")
        private Double cosineSimilarity;

        @Schema(description = "菜系匹配权重（默认0.25）")
        private Double cuisineMatch;

        @Schema(description = "烹饪时间权重（默认0.15）")
        private Double timeScore;

        @Schema(description = "热量匹配权重（默认0.15）")
        private Double calorieScore;

        @Schema(description = "难度权重（默认0.05）")
        private Double difficultyScore;

        public static WeightsDTO defaultWeights() {
            return WeightsDTO.builder()
                    .cosineSimilarity(0.4)
                    .cuisineMatch(0.25)
                    .timeScore(0.15)
                    .calorieScore(0.15)
                    .difficultyScore(0.05)
                    .build();
        }

        public static WeightsDTO busyMode() {
            return WeightsDTO.builder()
                    .cosineSimilarity(0.25)
                    .cuisineMatch(0.15)
                    .timeScore(0.40)
                    .calorieScore(0.15)
                    .difficultyScore(0.05)
                    .build();
        }

        public static WeightsDTO healthMode() {
            return WeightsDTO.builder()
                    .cosineSimilarity(0.30)
                    .cuisineMatch(0.15)
                    .timeScore(0.10)
                    .calorieScore(0.35)
                    .difficultyScore(0.10)
                    .build();
        }

        public static WeightsDTO tasteMode() {
            return WeightsDTO.builder()
                    .cosineSimilarity(0.50)
                    .cuisineMatch(0.30)
                    .timeScore(0.10)
                    .calorieScore(0.05)
                    .difficultyScore(0.05)
                    .build();
        }
    }
}
