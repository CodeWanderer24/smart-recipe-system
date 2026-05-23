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

/**
 * 购物清单任务表（执行落地的载体）
 * 定位：记录"待办事项"，即系统生成的购物单，用户买完一个勾掉一个
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "shopping_list", autoResultMap = true)
@Schema(name = "ShoppingList", description = "购物清单任务表")
public class ShoppingList implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 清单任务唯一ID（雪花算法）
     */
    @Schema(description = "清单任务ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属家庭ID（外键 -> family.id）
     */
    @Schema(description = "所属家庭ID")
    @TableField("family_id")
    private Long familyId;

    /**
     * 计划用餐日期（对应哪天的菜单）
     */
    @Schema(description = "计划用餐日期")
    @TableField("plan_date")
    private LocalDate planDate;

    /**
     * 清单详情快照（JSON 数组，设计亮点：存储合并同类项后的食材快照）
     * 格式：[{"name":"西红柿","amount":"500g","category":"VEG","status":0},
     * {"name":"牛肉","amount":"200g","category":"MEAT","status":1}]
     * status: 0=未买，1=已买
     */
    @Schema(description = "清单详情快照（JSON），每项含名称、数量、分类、购买状态")
    @TableField(value = "items_json", typeHandler = JacksonTypeHandler.class)
    private Object itemsJson;

    /**
     * 清单整体状态：0=进行中，1=已完成
     */
    @Schema(description = "清单整体状态（0:进行中，1:已完成）")
    @TableField("status")
    private Integer status;

    /**
     * 生成时间（自动填充）
     */
    @Schema(description = "清单生成时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 最后勾选时间（自动填充）
     */
    @Schema(description = "最后勾选时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
