package com.chenxu.recipejavabackend.service;

import com.chenxu.recipejavabackend.dto.ai.*;

public interface IPythonAiService {

    AIRecommendResponseDTO generateRecommend(Long familyId, Integer mealType, Integer targetCount, String mode);

    AIRecommendResponseDTO generateRecommendByData(AIRecommendRequestDTO request);

    SubstituteResponseDTO substituteRecipe(Long familyId, Long recipeId);

    ChatResponseDTO chatAsk(String question, Long familyId);
}
