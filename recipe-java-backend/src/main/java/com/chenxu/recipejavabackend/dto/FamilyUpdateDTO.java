package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 家庭组更新DTO
 *
 * @author chenxu
 */
@Data
@Schema(name = "FamilyUpdateDTO", description = "家庭组更新请求参数")
public class FamilyUpdateDTO {

    @NotNull(message = "家庭ID不能为空")
    @Schema(description = "家庭ID", example = "1")
    private Long id;

    @NotBlank(message = "家庭名称不能为空")
    @Schema(description = "家庭名称", example = "幸福之家")
    private String familyName;

    @Schema(description = "厨房硬件设施列表，如：[\"OVEN\", \"AIR_FRYER\"]")
    private List<String> kitchenAppliances;
}
