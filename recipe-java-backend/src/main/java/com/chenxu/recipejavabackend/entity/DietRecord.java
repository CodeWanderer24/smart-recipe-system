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
 * 饮食打卡记录表（闭环的核心）
 * 定位：记录用户"真正吃了什么"，是计算每日摄入热量、生成健康报表的数据源
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("diet_record")
@Schema(name = "DietRecord", description = "饮食打卡记录表")
public class DietRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 记录唯一ID（雪花算法）
     */
    @Schema(description = "记录唯一ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 打卡用户ID（外键 -> sys_user.id，加索引提升查询效率）
     */
    @Schema(description = "打卡用户ID")
    @TableField("user_id")
    private Long userId;

    /**
     * 所属家庭ID（外键 -> family.id，方便按家庭维度统计周报）
     */
    @Schema(description = "所属家庭ID")
    @TableField("family_id")
    private Long familyId;

    /**
     * 用餐日期，如：2024-10-27
     */
    @Schema(description = "用餐日期")
    @TableField("meal_date")
    private LocalDate mealDate;

    /**
     * 餐别：1=早餐，2=午餐，3=晚餐，4=加餐
     */
    @Schema(description = "餐别（1:早餐，2:午餐，3:晚餐，4:加餐）")
    @TableField("meal_type")
    private Integer mealType;

    /**
     * 关联食谱ID（外键 -> recipe.id）
     * 如果是系统推荐的菜则填此ID，用户自定义吃的则为 null
     */
    @Schema(description = "关联食谱ID（系统推荐的菜才有值）")
    @TableField("recipe_id")
    private Long recipeId;

    /**
     * 自定义食物名称（用户没选系统菜谱时手填，如：炸鸡腿、外卖汉堡）
     */
    @Schema(description = "自定义食物名称（未选系统菜谱时填写）")
    @TableField("custom_food_name")
    private String customFoodName;

    /**
     * 摄入份量（算法用此修正热量摄入）
     * 1.0=全部吃完，0.5=吃了一半，1.5=吃了超多
     */
    @Schema(description = "摄入份量（1.0:全吃，0.5:吃一半）")
    @TableField("intake_portion")
    private BigDecimal intakePortion;

    /**
     * 实际摄入热量（系统自动根据食谱总热量 × 份量计算后存入）
     */
    @Schema(description = "实际摄入热量（kcal），系统自动计算")
    @TableField("real_kcal")
    private Integer realKcal;

    /**
     * 打卡时间（自动填充）
     */
    @Schema(description = "打卡时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
