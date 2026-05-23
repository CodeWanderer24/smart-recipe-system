package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 食材营养原子库
 * 定位：计算宏观热量缺口、微量元素红线、硬性过敏原与宗教禁忌的"最小判定单元"
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "ingredient_base", autoResultMap = true)
@Schema(name = "IngredientBase", description = "食材营养原子库")
public class IngredientBase implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 食材唯一ID（雪花算法）
     */
    @Schema(description = "食材唯一ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 食材名称（唯一），如：西红柿、猪里脊、花生油
     */
    @Schema(description = "食材名称（唯一）")
    @TableField("name")
    private String name;

    /**
     * 食材类别，如：肉类、蔬菜、海鲜、碳水、调料
     */
    @Schema(description = "食材类别")
    @TableField("category")
    private String category;

    /**
     * 每100g热量（大卡），用于计算减脂/增肌目标
     */
    @Schema(description = "每100g热量（kcal）")
    @TableField("energy_kcal")
    private BigDecimal energyKcal;

    /**
     * 每100g蛋白质含量（g），用于增肌/孕期/发育期目标
     */
    @Schema(description = "每100g蛋白质（g）")
    @TableField("protein_g")
    private BigDecimal proteinG;

    /**
     * 每100g脂肪含量（g），用于脂肪肝/减脂病理判定
     */
    @Schema(description = "每100g脂肪（g）")
    @TableField("fat_g")
    private BigDecimal fatG;

    /**
     * 每100g碳水化合物含量（g）
     */
    @Schema(description = "每100g碳水化合物（g）")
    @TableField("carbs_g")
    private BigDecimal carbsG;

    /**
     * 每100g钠含量（mg），超标触发高血压红灯
     */
    @Schema(description = "每100g钠含量（mg）")
    @TableField("sodium_mg")
    private BigDecimal sodiumMg;

    /**
     * 每100g嘌呤含量（mg），海鲜内脏极高，触发痛风红灯
     */
    @Schema(description = "每100g嘌呤含量（mg）")
    @TableField("purine_mg")
    private BigDecimal purineMg;

    /**
     * 升糖指数（GI值），大于70触发糖尿病/控糖红灯
     */
    @Schema(description = "升糖指数（GI值），>70为高GI")
    @TableField("gi_value")
    private BigDecimal giValue;

    /**
     * 过敏原标签（多选 JSON 数组）
     * 可选值：PEANUT(花生), SEAFOOD(海鲜), LACTOSE(乳糖), SOY(大豆), GLUTEN(麸质)
     */
    @Schema(description = "过敏原标签（JSON），如：[\"PEANUT\", \"SEAFOOD\"]")
    @TableField(value = "allergen_tags", typeHandler = JacksonTypeHandler.class)
    private List<String> allergenTags;

    /**
     * 宗教/信仰禁忌标签（多选 JSON 数组）
     * 可选值：PORK(猪肉-清真避开), MEAT(荤腥-素食避开)
     */
    @Schema(description = "宗教禁忌标签（JSON），如：[\"PORK\", \"MEAT\"]")
    @TableField(value = "religious_tags", typeHandler = JacksonTypeHandler.class)
    private List<String> religiousTags;

    /**
     * 智能替换依据标签（多选 JSON 数组，用于供给侧平替检索）
     * 示例：["高蛋白", "白肉", "易熟"]
     */
    @Schema(description = "智能替换标签（JSON），如：[\"高蛋白\", \"白肉\"]")
    @TableField(value = "substitute_tags", typeHandler = JacksonTypeHandler.class)
    private List<String> substituteTags;
}
