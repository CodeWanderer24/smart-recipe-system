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
 * UGC 评分与评价表（社区与反馈）
 * 定位：记录用户主观感受，是推荐算法进行"协同过滤"的关键数据
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "recipe_comment", autoResultMap = true)
@Schema(name = "RecipeComment", description = "UGC评分与评价表")
public class RecipeComment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 评价唯一ID（雪花算法）
     */
    @Schema(description = "评价唯一ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 被评价食谱ID（外键 -> recipe.id，加索引）
     */
    @Schema(description = "被评价食谱ID")
    @TableField("recipe_id")
    private Long recipeId;

    /**
     * 评价用户ID（外键 -> sys_user.id）
     */
    @Schema(description = "评价用户ID")
    @TableField("user_id")
    private Long userId;

    /**
     * 星级评分（1~5星，核心算法依据）
     * 1星拉黑（降权），5星极好（加权推荐）
     */
    @Schema(description = "星级评分（1~5星）")
    @TableField("rating")
    private Integer rating;

    /**
     * 文字评价内容，如："太淡了"、"孩子很喜欢"
     */
    @Schema(description = "文字评价内容")
    @TableField("content")
    private String content;

    /**
     * 买家秀图片链接（JSON 数组）
     * 格式：["http://..../1.jpg", "http://..../2.jpg"]
     */
    @Schema(description = "买家秀图片链接（JSON），如：[\"url1\", \"url2\"]")
    @TableField(value = "img_urls", typeHandler = JacksonTypeHandler.class)
    private List<String> imgUrls;

    /**
     * 审核状态（内容风控关键字段）
     * 0=待审核（默认，刚提交不对外显示），1=审核通过，2=已驳回
     */
    @Schema(description = "审核状态（0:待审，1:通过，2:驳回）")
    @TableField("audit_status")
    private Integer auditStatus;

    /**
     * 评价时间（自动填充）
     */
    @Schema(description = "评价时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
