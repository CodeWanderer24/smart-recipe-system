package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Schema(description = "饮食打卡记录展示对象")
public class DietRecordVO {
    @Schema(description = "记录唯一ID")
    private Long id;

    @Schema(description = "用餐日期")
    private LocalDate mealDate;

    @Schema(description = "餐别（1早 2午 3晚 4加餐）")
    private Integer mealType;

    @Schema(description = "食谱ID")
    private Long recipeId;

    @Schema(description = "食谱名称")
    private String recipeName;

    @Schema(description = "食谱封面图")
    private String coverUrl;

    @Schema(description = "实际摄入比例")
    private BigDecimal intakePortion;

    @Schema(description = "实际摄入热量")
    private Integer realKcal;

    @Schema(description = "打卡时间")
    private LocalDateTime createTime;
}