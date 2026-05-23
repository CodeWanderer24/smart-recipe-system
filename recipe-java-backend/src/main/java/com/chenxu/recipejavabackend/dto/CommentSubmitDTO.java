package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(name = "CommentSubmitDTO", description = "提交评价请求")
public class CommentSubmitDTO {

    @NotNull(message = "食谱ID不能为空")
    @Schema(description = "食谱ID")
    private Long recipeId;

    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分最低为1星")
    @Max(value = 5, message = "评分最高为5星")
    @Schema(description = "星级评分(1-5)")
    private Integer rating;

    @NotBlank(message = "评价内容不能为空")
    @Schema(description = "评价文字内容")
    private String content;

    @Schema(description = "上传的图片URL列表")
    private List<String> imgUrls;
}