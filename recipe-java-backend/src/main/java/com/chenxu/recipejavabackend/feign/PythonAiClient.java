package com.chenxu.recipejavabackend.feign;

import com.chenxu.recipejavabackend.dto.ai.AIRecommendRequestDTO;
import com.chenxu.recipejavabackend.dto.ai.AIRecommendResponseDTO;
import com.chenxu.recipejavabackend.dto.ai.ChatRequestDTO;
import com.chenxu.recipejavabackend.dto.ai.ChatResponseDTO;
import com.chenxu.recipejavabackend.dto.ai.SubstituteRequestDTO;
import com.chenxu.recipejavabackend.dto.ai.SubstituteResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
    name = "python-ai-service",
    url = "${python.ai.service.url:http://localhost:8000}",
    fallbackFactory = PythonAiClientFallbackFactory.class
)
public interface PythonAiClient {

    @PostMapping("/api/recommend")
    PythonAiResult<AIRecommendResponseDTO> generateRecommend(@RequestBody AIRecommendRequestDTO request);

    @PostMapping("/api/recommend/substitute")
    PythonAiResult<SubstituteResponseDTO> substituteRecipe(@RequestBody SubstituteRequestDTO request);

    @PostMapping("/api/chat/ask")
    PythonAiResult<ChatResponseDTO> chatAsk(@RequestBody ChatRequestDTO request);

    @GetMapping("/health")
    PythonAiResult<Object> health();
}
