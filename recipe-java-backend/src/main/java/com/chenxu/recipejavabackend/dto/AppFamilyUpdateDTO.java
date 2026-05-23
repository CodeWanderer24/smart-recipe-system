package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * C端家庭信息更新DTO
 *
 * @author chenxu
 */
@Data
@Schema(name = "AppFamilyUpdateDTO", description = "C端家庭信息更新请求参数")
public class AppFamilyUpdateDTO {

    @NotBlank(message = "家庭名称不能为空")
    @Schema(description = "家庭名称", example = "幸福之家")
    private String familyName;

    @Schema(description = "厨房硬件设施列表，如：[\"OVEN\", \"AIR_FRYER\"]")
    private List<String> kitchenAppliances;
}
