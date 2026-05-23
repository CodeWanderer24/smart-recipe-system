package com.chenxu.recipejavabackend.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ChatResponseDTO", description = "AI问答响应DTO")
public class ChatResponseDTO {

    @Schema(description = "回答内容")
    private String answer;

    @Schema(description = "参考来源列表")
    private List<String> sources;
}
