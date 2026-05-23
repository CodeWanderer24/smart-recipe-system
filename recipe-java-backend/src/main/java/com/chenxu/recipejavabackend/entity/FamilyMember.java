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
 * 家庭成员基础生理表
 * 定位：记录物理层面、基础的、用于计算 BMR（基础代谢）和 TDEE（总消耗）的指标
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("family_member")
@Schema(name = "FamilyMember", description = "家庭成员基础生理表")
public class FamilyMember implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 成员唯一ID（雪花算法）
     */
    @Schema(description = "成员唯一ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联的 family_id（外键）
     */
    @Schema(description = "所属家庭ID")
    @TableField("family_id")
    private Long familyId;

    /**
     * 如果该成员有系统账号则绑定（可为空，如老人、小孩）
     */
    @Schema(description = "关联的系统用户ID（可为空）")
    @TableField("user_id")
    private Long userId;

    /**
     * 成员称呼（如：父亲、本人、大宝）
     */
    @Schema(description = "成员称呼")
    @TableField("role_name")
    private String roleName;

    /**
     * 性别：1=男，0=女
     */
    @Schema(description = "性别（1:男，0:女）")
    @TableField("gender")
    private Integer gender;

    /**
     * 出生日期（用于动态计算精确年龄，比直接存年龄更准确）
     */
    @Schema(description = "出生日期（用于动态计算年龄）")
    @TableField("birth_date")
    private LocalDate birthDate;

    /**
     * 身高（cm），保留两位小数，如 175.50
     */
    @Schema(description = "身高（cm）")
    @TableField("height")
    private BigDecimal height;

    /**
     * 体重（kg），保留两位小数，如 70.20
     */
    @Schema(description = "体重（kg）")
    @TableField("weight")
    private BigDecimal weight;

    /**
     * 日常活动强度：
     * 1=极轻（久坐办公室），2=轻度，3=中度，4=重度（体力劳动者）
     */
    @Schema(description = "日常活动强度（1:极轻，2:轻度，3:中度，4:重度）")
    @TableField("activity_level")
    private Integer activityLevel;

    /**
     * 特殊生理阶段：
     * 0=无，1=孕期（需额外叶酸/蛋白质），2=哺乳期，3=青少年发育期
     */
    @Schema(description = "特殊生理阶段（0:无，1:孕期，2:哺乳期，3:青少年发育期）")
    @TableField("special_stage")
    private Integer specialStage;

    /**
     * 数据更新时间（体重变化时更新，自动填充）
     */
    @Schema(description = "最后更新时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
