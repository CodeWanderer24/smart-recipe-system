package com.chenxu.recipejavabackend.feign;

import com.chenxu.recipejavabackend.dto.ai.AIRecommendRequestDTO;
import com.chenxu.recipejavabackend.dto.ai.AIRecommendResponseDTO;
import com.chenxu.recipejavabackend.dto.ai.ChatRequestDTO;
import com.chenxu.recipejavabackend.dto.ai.ChatResponseDTO;
import com.chenxu.recipejavabackend.dto.ai.SubstituteRequestDTO;
import com.chenxu.recipejavabackend.dto.ai.SubstituteResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PythonAiClientFallbackFactory implements FallbackFactory<PythonAiClient> {

    @Override
    public PythonAiClient create(Throwable cause) {
        log.error("Python AI 服务调用失败: {}", cause.getMessage());

        return new PythonAiClient() {
            @Override
            public PythonAiResult<Object> health() {
                return PythonAiResult.error("Python AI 服务不可用: " + cause.getMessage());
            }

            @Override
            public PythonAiResult<AIRecommendResponseDTO> generateRecommend(AIRecommendRequestDTO request) {
                return PythonAiResult.error("推荐服务暂时不可用，请稍后重试");
            }

            @Override
            public PythonAiResult<SubstituteResponseDTO> substituteRecipe(SubstituteRequestDTO request) {
                return PythonAiResult.error("替换服务暂时不可用，请稍后重试");
            }

            @Override
            public PythonAiResult<ChatResponseDTO> chatAsk(ChatRequestDTO request) {
                return PythonAiResult.error("问答服务暂时不可用，请稍后重试");
            }
        };
    }
}
