package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 家庭组主表
 * 定位：把人聚在一起的容器，同时记录家庭公共环境约束（厨房硬件设施）
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "family", autoResultMap = true)
@Schema(name = "Family", description = "家庭组主表")
public class Family implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 家庭唯一ID（雪花算法）
     */
    @Schema(description = "家庭唯一ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 创建者（群主）的 user_id
     */
    @Schema(description = "创建者的 user_id")
    @TableField("creator_id")
    private Long creatorId;

    /**
     * 家庭名称（如：陈旭的家）
     */
    @Schema(description = "家庭名称")
    @TableField("family_name")
    private String familyName;

    /**
     * 【场景约束】厨房硬件设施（JSON数组）
     * 可选值：OVEN(烤箱), AIR_FRYER(空气炸锅), MICROWAVE(微波炉), STEAMER(蒸锅), etc.
     */
    @Schema(description = "厨房硬件设施列表（JSON），如：[\"OVEN\", \"AIR_FRYER\"]")
    @TableField(value = "kitchen_appliances", typeHandler = JacksonTypeHandler.class)
    private List<String> kitchenAppliances;

    /**
     * 创建时间（自动填充）
     */
    @Schema(description = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 逻辑删除：0=正常，1=已解散
     */
    @Schema(description = "逻辑删除（0:正常，1:已解散）")
    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
}
