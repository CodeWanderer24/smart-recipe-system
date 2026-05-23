package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 局部更新成员基础生理指标的轻量级 DTO
 */
@Data
@Schema(name = "MemberBasicUpdateDTO", description = "家庭成员基础生理指标局部更新请求体")
public class MemberBasicUpdateDTO {

    @Schema(description = "成员ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1001")
    @NotNull(message = "成员ID不能为空")
    private Long id;

    @Schema(description = "身高 (cm)", example = "175.5")
    @DecimalMin(value = "50.0", message = "身高不能低于50cm")
    @DecimalMax(value = "250.0", message = "身高不能超过250cm")
    private BigDecimal height;

    @Schema(description = "体重 (kg)", example = "65.5")
    @DecimalMin(value = "2.0", message = "体重不能低于2kg")
    @DecimalMax(value = "300.0", message = "体重不能超过300kg")
    private BigDecimal weight;

    @Schema(description = "日常活动强度：1=极轻, 2=轻度, 3=中度, 4=重度", example = "2")
    @jakarta.validation.constraints.Min(value = 1, message = "活动强度不能小于1")
    @jakarta.validation.constraints.Max(value = 4, message = "活动强度不能大于4")
    private Integer activityLevel;
}
