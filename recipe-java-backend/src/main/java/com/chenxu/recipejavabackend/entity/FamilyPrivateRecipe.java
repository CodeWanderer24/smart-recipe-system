package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 家庭私房菜谱表
 * 定位：允许用户上传系统库里没有的菜（如"妈妈牌红烧肉"），数据按家庭隔离，参与推荐
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "family_private_recipe", autoResultMap = true)
@Schema(name = "FamilyPrivateRecipe", description = "家庭私房菜谱表")
public class FamilyPrivateRecipe implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 私房菜唯一ID（雪花算法）
     */
    @Schema(description = "私房菜ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属家庭ID（数据隔离关键点，只有本家庭成员可见）
     */
    @Schema(description = "所属家庭ID（数据隔离核心）")
    @TableField("family_id")
    private Long familyId;

    /**
     * 创建者ID（user_id，外键 -> sys_user.id）
     */
    @Schema(description = "创建者ID")
    @TableField("creator_id")
    private Long creatorId;

    /**
     * 私房菜名称
     */
    @Schema(description = "私房菜名称")
    @TableField("recipe_name")
    private String recipeName;

    /**
     * 封面图 URL
     */
    @Schema(description = "封面图URL")
    @TableField("cover_url")
    private String coverUrl;

    /**
     * 简化版食材清单（JSON 数组，结构不必像系统菜谱那么严谨）
     * 格式：[{"name":"五花肉", "amount":"500g"}, {"name":"冰糖", "amount":"20g"}]
     */
    @Schema(description = "简化版食材清单（JSON），如：[{\"name\":\"五花肉\",\"amount\":\"500g\"}]")
    @TableField(value = "ingredients_json", typeHandler = JacksonTypeHandler.class)
    private Object ingredientsJson;

    /**
     * 简易步骤文本（用户手写的做法，长文本）
     */
    @Schema(description = "简易步骤文本")
    @TableField("steps_text")
    private String stepsText;

    /**
     * 估算热量（系统尝试根据食材 JSON 自动估算的参考值）
     */
    @Schema(description = "估算热量（kcal），系统自动估算")
    @TableField("estimated_kcal")
    private Integer estimatedKcal;

    /**
     * 创建时间（自动填充）
     */
    @Schema(description = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
