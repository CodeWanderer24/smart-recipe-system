package com.chenxu.recipejavabackend.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
@Schema(name = "SubstituteRequestDTO", description = "食谱替换请求DTO")
public class SubstituteRequestDTO {

    @Schema(description = "家庭ID", required = true, example = "1")
    private Long familyId;

    @Schema(description = "原食谱ID", required = true, example = "101")
    private Long recipeId;
}
