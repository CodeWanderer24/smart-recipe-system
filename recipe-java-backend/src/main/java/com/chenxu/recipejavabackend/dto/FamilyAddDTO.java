package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 家庭组新增DTO
 *
 * @author chenxu
 */
@Data
@Schema(name = "FamilyAddDTO", description = "家庭组新增请求参数")
public class FamilyAddDTO {

    @NotBlank(message = "家庭名称不能为空")
    @Schema(description = "家庭名称", example = "幸福之家")
    private String familyName;

    @NotNull(message = "创建者ID不能为空")
    @Schema(description = "创建者ID", example = "1")
    private Long creatorId;

    @Schema(description = "厨房硬件设施列表，如：[\"OVEN\", \"AIR_FRYER\"]")
    private List<String> kitchenAppliances;
}
