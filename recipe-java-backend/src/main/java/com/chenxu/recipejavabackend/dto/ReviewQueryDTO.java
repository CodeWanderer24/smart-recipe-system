package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(name = "ReviewQueryDTO", description = "评价审核列表查询条件")
public class ReviewQueryDTO {

    @Schema(description = "当前页码")
    private Integer pageNo = 1;

    @Schema(description = "每页条数")
    private Integer pageSize = 10;

    @Schema(description = "食谱名称（模糊搜索）")
    private String recipeName;

    @Schema(description = "审核状态：0=待审核，1=通过，2=驳回")
    private Integer auditStatus = 0;
}