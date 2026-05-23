package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 结构化食谱主表（完美对齐用户画像）
 * 定位：综合评价对象，彻底补全口味滑块、硬件场景、菜系等主观偏好维度
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "recipe", autoResultMap = true)
@Schema(name = "Recipe", description = "结构化食谱主表")
public class Recipe implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 食谱唯一ID（雪花算法）
     */
    @Schema(description = "食谱唯一ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜名（如果包含用户挑食词汇如"苦瓜炒蛋"，算法直接降权）
     */
    @Schema(description = "菜名")
    @TableField("recipe_name")
    private String recipeName;

    /**
     * 菜品封面图 URL
     */
    @Schema(description = "封面图URL")
    @TableField("cover_url")
    private String coverUrl;

    /**
     * 菜系类型（完全对齐用户偏好）
     * 可选值：SICHUAN(川湘), CANTONESE(粤菜), ZHEJIANG(江浙), NORTHERN(北方), WESTERN(西式)
     */
    @Schema(description = "菜系类型，如：SICHUAN、CANTONESE")
    @TableField("cuisine_type")
    private String cuisineType;

    /**
     * 辣度（对齐用户画像的辣度滑块）：0=不辣，1=微辣，2=中辣，3=重辣
     */
    @Schema(description = "辣度（0:不辣 ~ 3:重辣）")
    @TableField("spiciness_level")
    private Integer spicinessLevel;

    /**
     * 甜度（对齐用户画像的甜度滑块）：1(极淡) ~ 5(重甜)
     */
    @Schema(description = "甜度（1:极淡 ~ 5:重甜）")
    @TableField("sweetness_level")
    private Integer sweetnessLevel;

    /**
     * 咸度（对齐用户画像的咸度滑块）：1(清淡) ~ 5(重口)
     */
    @Schema(description = "咸度（1:清淡 ~ 5:重口）")
    @TableField("saltiness_level")
    private Integer saltinessLevel;

    /**
     * 所需厨房硬件（对比家庭主表的 kitchen_appliances 字段）
     * 如：OVEN(需要烤箱), AIR_FRYER(需要空气炸锅)，null表示普通炉灶即可
     */
    @Schema(description = "所需厨房硬件，如：OVEN、MICROWAVE，null表示无特殊要求")
    @TableField("req_appliance")
    private String reqAppliance;

    /**
     * 总耗时（分钟），久坐加班族优先推荐耗时短的
     */
    @Schema(description = "总烹饪耗时（分钟）")
    @TableField("prep_time_min")
    private Integer prepTimeMin;

    /**
     * 适合特殊生理阶段（多选 JSON 数组）
     * 可选值：PREGNANCY(孕期适宜), BREASTFEEDING(哺乳期), TEENAGER(青少年发育期适宜)
     */
    @Schema(description = "适合的特殊生理阶段（JSON），如：[\"PREGNANCY\", \"TEENAGER\"]")
    @TableField(value = "suit_special_stage", typeHandler = JacksonTypeHandler.class)
    private List<String> suitSpecialStage;

    /**
     * 烹饪难度：1=简单，2=中等，3=困难
     */
    @Schema(description = "烹饪难度（1:简单，2:中等，3:困难）")
    @TableField("difficulty_level")
    private Integer difficulty;

    /**
     * 详细图文步骤（JSON 数组，每步包含描述、图片URL、计时秒数）
     * 格式：[{"step":1,"desc":"热锅冷油","img_url":"...","timer_sec":30}, ...]
     */
    @Schema(description = "详细烹饪步骤（JSON），每步含描述、图片、计时")
    @TableField(value = "cooking_steps", typeHandler = JacksonTypeHandler.class)
    private List<Object> cookingSteps;

    /**
     * 食谱总热量（冗余字段，系统自动计算后存入，加速查询过滤）
     */
    @Schema(description = "总热量（kcal），系统自动计算")
    @TableField("total_kcal")
    private Integer totalKcal;

    /**
     * 是否高钠菜：0=否，1=是（快速过滤高血压患者，基于食材表计算打标）
     */
    @Schema(description = "是否高钠（0:否，1:是），高血压患者快速过滤")
    @TableField("is_high_sodium")
    private Integer isHighSodium;

    /**
     * 是否高GI菜：0=否，1=是（快速过滤糖尿病患者，基于食材表计算打标）
     */
    @Schema(description = "是否高GI（0:否，1:是），糖尿病患者快速过滤")
    @TableField("is_high_gi")
    private Integer isHighGi;

    /**
     * 状态：0=下架/草稿，1=上架
     */
    @Schema(description = "状态（0:下架/草稿，1:上架）")
    @TableField("status")
    private Integer status;

    /**
     * 浏览量
     */
    @Schema(description = "浏览量")
    @TableField("view_count")
    private Integer viewCount;

    /**
     * 收藏量
     */
    @Schema(description = "收藏量")
    @TableField("collect_count")
    private Integer collectCount;

    /**
     * 平均评分
     */
    @Schema(description = "平均评分")
    @TableField("rating_score")
    private java.math.BigDecimal ratingScore;
}
