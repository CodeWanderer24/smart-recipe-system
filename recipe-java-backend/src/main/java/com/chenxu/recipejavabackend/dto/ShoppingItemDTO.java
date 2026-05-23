package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "购物清单食材项")
public class ShoppingItemDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "食材ID")
    private Long id;

    @Schema(description = "食材名称")
    private String name;

    @Schema(description = "食材数量（含单位，如500g）")
    private String amount;

    @Schema(description = "食材数量（数值部分）")
    private Double amountValue;

    @Schema(description = "单位（g、个、把等）")
    private String unit;

    @Schema(description = "食材一级分类（如：MEAT、VEG、OTHER）")
    private String category;

    @Schema(description = "食材二级分类（如：茄果类、根茎类）")
    private String subCategory;

    @Schema(description = "购买状态（0:未购买，1:已购买）")
    private Integer status;

    @Schema(description = "超市区域（如：生鲜区、调味区）")
    private String marketArea;

    @Schema(description = "关联的食谱名称列表")
    private java.util.List<String> relatedRecipes;
}