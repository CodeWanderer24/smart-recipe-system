package com.chenxu.recipejavabackend.service.impl;

import com.chenxu.recipejavabackend.dto.ai.*;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.feign.PythonAiClient;
import com.chenxu.recipejavabackend.feign.PythonAiResult;
import com.chenxu.recipejavabackend.service.IPythonAiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PythonAiServiceImpl implements IPythonAiService {

    private final PythonAiClient pythonAiClient;

    @Override
    public AIRecommendResponseDTO generateRecommend(Long familyId, Integer mealType, Integer targetCount, String mode) {
        AIRecommendRequestDTO request = AIRecommendRequestDTO.builder()
                .familyId(familyId)
                .mealType(mealType != null ? mealType : 3)
                .targetCount(targetCount != null ? targetCount : 3)
                .mode(mode != null ? mode : "B")
                .build();

        return generateRecommendByData(request);
    }

    @Override
    public AIRecommendResponseDTO generateRecommendByData(AIRecommendRequestDTO request) {
        log.info("调用Python AI推荐服务(Push模式): familyId={}, memberCount={}, mealType={}, mode={}",
                request.getFamilyId(), 
                request.getMembers() != null ? request.getMembers().size() : 0,
                request.getMealType(), 
                request.getMode());

        PythonAiResult<AIRecommendResponseDTO> result = pythonAiClient.generateRecommend(request);

        // 增加对 1001（候选池为空）的业务处理
        if (result.getCode() == 1001) {
            log.warn("Python AI 候选池为空: {}", result.getMsg());
            throw new BusinessException(result.getMsg());
        } else if (!result.isSuccess()) {
            log.error("Python AI 推荐服务调用失败: code={}, msg={}", result.getCode(), result.getMsg());
            throw new RuntimeException(result.getMsg());
        }

        return result.getData();
    }

    @Override
    public SubstituteResponseDTO substituteRecipe(Long familyId, Long recipeId) {
        SubstituteRequestDTO request = SubstituteRequestDTO.builder()
                .familyId(familyId)
                .recipeId(recipeId)
                .build();

        log.info("调用Python AI替换服务: familyId={}, recipeId={}", familyId, recipeId);

        PythonAiResult<SubstituteResponseDTO> result = pythonAiClient.substituteRecipe(request);

        if (!result.isSuccess()) {
            log.error("Python AI 替换服务调用失败: {}", result.getMsg());
            throw new RuntimeException("AI 替换服务暂时不可用: " + result.getMsg());
        }

        return result.getData();
    }

    @Override
    public ChatResponseDTO chatAsk(String question, Long familyId) {
        ChatRequestDTO request = ChatRequestDTO.builder()
                .question(question)
                .familyId(familyId)
                .build();

        log.info("调用Python AI问答服务: familyId={}, question={}", familyId, question);

        PythonAiResult<ChatResponseDTO> result = pythonAiClient.chatAsk(request);

        if (!result.isSuccess()) {
            log.error("Python AI 问答服务调用失败: {}", result.getMsg());
            throw new RuntimeException("AI 问答服务暂时不可用: " + result.getMsg());
        }

        return result.getData();
    }
}
