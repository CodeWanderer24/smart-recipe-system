package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日营养摄入统计表（系统的"体检单"）
 * 定位：报表加速表，由定时任务或每次打卡后自动聚合计算，前端 0.01 秒出图
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("daily_nutrition_stats")
@Schema(name = "DailyNutritionStats", description = "每日营养摄入统计表（报表加速表）")
public class DailyNutritionStats implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 统计记录唯一ID（雪花算法）
     */
    @Schema(description = "统计ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联用户ID（外键 -> sys_user.id，加索引）
     */
    @Schema(description = "关联用户ID")
    @TableField("user_id")
    private Long userId;

    /**
     * 统计日期（每人每天一条记录，与 user_id 联合唯一）
     */
    @Schema(description = "统计日期，如：2024-10-31")
    @TableField("stat_date")
    private LocalDate statDate;

    /**
     * 今日总摄入热量（kcal，核心字段）
     */
    @Schema(description = "今日总摄入热量（kcal）")
    @TableField("total_intake_kcal")
    private Integer totalIntakeKcal;

    /**
     * 今日蛋白质摄入量（g）
     */
    @Schema(description = "今日蛋白质摄入（g）")
    @TableField("protein_intake")
    private BigDecimal proteinIntake;

    /**
     * 今日脂肪摄入量（g）
     */
    @Schema(description = "今日脂肪摄入（g）")
    @TableField("fat_intake")
    private BigDecimal fatIntake;

    /**
     * 今日碳水化合物摄入量（g）
     */
    @Schema(description = "今日碳水摄入（g）")
    @TableField("carbs_intake")
    private BigDecimal carbsIntake;

    /**
     * 今日目标热量（对比 total_intake_kcal，超标则前端显示红色进度条）
     */
    @Schema(description = "今日目标热量（kcal），超标则显示红色警告")
    @TableField("target_kcal")
    private Integer targetKcal;

    /**
     * 统计生成时间（自动填充）
     */
    @Schema(description = "统计生成时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
