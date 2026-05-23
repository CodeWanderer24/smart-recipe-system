package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(name = "RecipeCommentVO", description = "食谱评价展示对象")
public class RecipeCommentVO {
    @Schema(description = "评价ID")
    private Long id;

    @Schema(description = "被评价食谱ID")
    private Long recipeId;

    @Schema(description = "食谱名称")
    private String recipeName;

    @Schema(description = "评价用户ID")
    private Long userId;

    @Schema(description = "评价用户昵称")
    private String userNickname;

    @Schema(description = "星级评分")
    private Integer rating;

    @Schema(description = "文字评价内容")
    private String content;

    @Schema(description = "买家秀图片")
    private List<String> imgUrls;

    @Schema(description = "评价时间")
    private LocalDateTime createTime;
}