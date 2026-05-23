package com.chenxu.recipejavabackend.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
@Schema(name = "ChatRequestDTO", description = "AI问答请求DTO")
public class ChatRequestDTO {

    @Schema(description = "问题内容", required = true, example = "高血压患者适合吃什么菜？")
    private String question;

    @Schema(description = "家庭ID（可选，带此参数可获得个性化建议）", example = "1")
    private Long familyId;

    @Schema(description = "对话历史 [[{\"role\":\"user\",\"content\":\"...\"},{\"role\":\"assistant\",\"content\":\"...\"}]]")
    private List<Map<String, String>> history;
}
