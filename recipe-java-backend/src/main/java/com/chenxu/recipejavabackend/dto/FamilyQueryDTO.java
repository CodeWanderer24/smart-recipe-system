package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 家庭组列表查询 DTO
 *
 * @author chenxu
 */
@Data
@Schema(name = "FamilyQueryDTO", description = "家庭组列表查询条件")
public class FamilyQueryDTO {

    @Schema(description = "当前页码", example = "1")
    private Integer pageNo = 1;

    @Schema(description = "每页数量", example = "10")
    private Integer pageSize = 10;

    @Schema(description = "家庭名称（模糊搜索）", example = "陈旭的家")
    private String familyName;
}
