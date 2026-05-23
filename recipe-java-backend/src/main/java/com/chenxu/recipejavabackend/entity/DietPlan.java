package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 长期饮食规划表（系统的"日程表"）
 * 定位：连接"食谱库"与"购物清单"的桥梁，记录用户"未来打算吃什么"
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "diet_plan", autoResultMap = true)
@Schema(name = "DietPlan", description = "长期饮食规划表")
public class DietPlan implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规划唯一ID（雪花算法）
     */
    @Schema(description = "规划ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属家庭ID（外键 -> family.id，数据核心关联点，加索引）
     */
    @Schema(description = "所属家庭ID（核心关联）")
    @TableField("family_id")
    private Long familyId;

    /**
     * 规划日期，支持一次生成一周数据（多条记录）
     */
    @Schema(description = "规划日期，如：2024-11-01")
    @TableField("plan_date")
    private LocalDate planDate;

    /**
     * 餐别：1=早餐，2=午餐，3=晚餐
     */
    @Schema(description = "餐别（1:早餐，2:午餐，3:晚餐）")
    @TableField("meal_type")
    private Integer mealType;

    /**
     * 当餐菜谱ID列表（JSON 数组，核心设计：支持一餐多菜）
     * 格式：[1001, 1005, 1009]（代表这顿饭选了3个菜）
     */
    @Schema(description = "当餐菜谱ID列表（JSON），如：[1001, 1005, 1009]")
    @TableField(value = "recipe_ids_json", typeHandler = JacksonTypeHandler.class)
    private List<Long> recipeIdsJson;

    /**
     * 当餐总热量预估（推荐时算好存下，方便周报对比"计划热量 vs 实际摄入"）
     */
    @Schema(description = "当餐总热量预估（kcal）")
    @TableField("total_kcal")
    private Integer totalKcal;

    /**
     * 执行状态：0=计划中，1=已完成打卡，2=已取消
     */
    @Schema(description = "执行状态（0:计划中，1:已完成，2:已取消）")
    @TableField("status")
    private Integer status;

    /**
     * 生成时间（自动填充）
     */
    @Schema(description = "规划生成时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
