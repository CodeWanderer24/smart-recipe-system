package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 食谱-食材组成关联表（桥梁表）
 * 定位：能向上算出菜的总热量，向下生成精准购物清单，支持"食材智能替换"逻辑
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("recipe_ingredient_rel")
@Schema(name = "RecipeIngredientRel", description = "食谱-食材关联表")
public class RecipeIngredientRel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联记录唯一ID（雪花算法）
     */
    @Schema(description = "关联记录唯一ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属食谱ID（外键 -> recipe.id）
     */
    @Schema(description = "所属食谱ID")
    @TableField("recipe_id")
    private Long recipeId;

    /**
     * 所需食材ID（外键 -> ingredient_base.id）
     */
    @Schema(description = "所需食材ID")
    @TableField("ingredient_id")
    private Long ingredientId;

    /**
     * 该食材所需克数（核心数值：用于按比例相乘算出整道菜的营养总和）
     */
    @Schema(description = "所需克数（g），核心计算字段")
    @TableField("amount_g")
    private Integer amountG;

    /**
     * 食材处理方式，如："切丁"、"剁碎"、"切片"（增强烹饪导航体验）
     */
    @Schema(description = "食材处理方式，如：切丁、切片")
    @TableField("process_method")
    private String processMethod;

    /**
     * 是否允许智能替换：
     * 1=允许（如主菜"牛肉"可换成"羊肉"），0=不许（如调料"盐"不可替换）
     * 极大减轻算法的计算负担
     */
    @Schema(description = "是否允许智能替换（0:不许，1:允许）")
    @TableField("is_substitutable")
    private Integer isSubstitutable;
}
