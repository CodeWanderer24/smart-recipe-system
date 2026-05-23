package com.chenxu.recipejavabackend.service.impl;

import com.chenxu.recipejavabackend.dto.ai.AIRecommendRequestDTO;
import com.chenxu.recipejavabackend.dto.ai.AIRecommendRequestDTO.MemberProfileDTO;
import com.chenxu.recipejavabackend.dto.ai.AIRecommendResponseDTO;
import com.chenxu.recipejavabackend.dto.ai.AIRecommendResponseDTO.RecipeWithWarningDTO;
import com.chenxu.recipejavabackend.dto.ai.AIRecommendResponseDTO.WarningDTO;
import com.chenxu.recipejavabackend.dto.ai.SubstituteResponseDTO;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.service.IAppFamilyService;
import com.chenxu.recipejavabackend.service.IAppRecommendService;
import com.chenxu.recipejavabackend.service.IPythonAiService;
import com.chenxu.recipejavabackend.service.IRecipeService;
import com.chenxu.recipejavabackend.vo.AppFamilyVO;
import com.chenxu.recipejavabackend.vo.MemberProfileVO;
import com.chenxu.recipejavabackend.vo.RecipeDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppRecommendServiceImpl implements IAppRecommendService {

    private final IAppFamilyService appFamilyService;
    private final IPythonAiService pythonAiService;
    private final IRecipeService recipeService;

    @Override
    public List<RecipeDetailVO> generateFamilyMealPlan(Integer mealType) {
        AppFamilyVO myFamily = appFamilyService.getMyFamily();
        if (myFamily == null || myFamily.getFamilyId() == null) {
            throw new BusinessException("请先创建家庭并添加成员");
        }

        log.info("开始为家庭[{}]生成AI配餐方案，餐别: {}", myFamily.getFamilyId(), mealType);

        List<MemberProfileDTO> memberDTOs = convertMembersToDTO(myFamily.getMembers());

        AIRecommendRequestDTO aiRequest = AIRecommendRequestDTO.builder()
                .familyId(myFamily.getFamilyId())
                .mealType(mealType != null ? mealType : 3)
                .targetCount(4)
                .mode("B")
                .members(memberDTOs)
                .kitchenAppliances(myFamily.getKitchenAppliances())
                .build();

        AIRecommendResponseDTO response;
        try {
            response = pythonAiService.generateRecommendByData(aiRequest);
        } catch (Exception e) {
            log.error("调用Python AI服务失败: {}", e.getMessage());
            if (e.getMessage() != null && e.getMessage().contains("菜品仅剩")) {
                throw new BusinessException(e.getMessage());
            }
            throw new BusinessException("AI推荐服务暂时不可用，请稍后再试");
        }

        if (response == null) {
            throw new BusinessException("AI推荐返回结果为空");
        }

        List<RecipeDetailVO> resultList = new ArrayList<>();

        List<RecipeWithWarningDTO> modeBRecipes = response.getModeBRecipes();
        if (modeBRecipes != null && !modeBRecipes.isEmpty()) {
            for (RecipeWithWarningDTO item : modeBRecipes) {
                if (item.getRecipe() == null) {
                    continue;
                }
                Long recipeId = item.getRecipe().getRecipeId();

                RecipeDetailVO detailVO = recipeService.getDetail(recipeId);
                if (detailVO == null) {
                    log.warn("食谱[{}]在本地数据库不存在，跳过", recipeId);
                    continue;
                }
                
                // 使用 Python AI 返回的食材数据（优先于数据库查询）
                AIRecommendResponseDTO.RecipeDetailDTO aiRecipe = item.getRecipe();
                log.info("食谱[{}] AI返回数据检查 - ingredients是否为null: {}, ingredients大小: {}", 
                    recipeId, 
                    aiRecipe.getIngredients() == null ? "是" : "否",
                    aiRecipe.getIngredients() != null ? aiRecipe.getIngredients().size() : 0);
                
                if (aiRecipe.getIngredients() != null && !aiRecipe.getIngredients().isEmpty()) {
                    List<com.chenxu.recipejavabackend.vo.RecipeIngredientDetailVO> ingredientList = new ArrayList<>();
                    for (AIRecommendResponseDTO.IngredientDTO ing : aiRecipe.getIngredients()) {
                        com.chenxu.recipejavabackend.vo.RecipeIngredientDetailVO ingVO = new com.chenxu.recipejavabackend.vo.RecipeIngredientDetailVO();
                        ingVO.setIngredientId(ing.getIngredientId());
                        ingVO.setIngredientName(ing.getName());
                        ingVO.setAmountG(ing.getAmountG());
                        ingVO.setIngredientCategory(ing.getCategory());
                        ingredientList.add(ingVO);
                        log.debug("食谱[{}] 食材: id={}, name={}, amount={}g, category={}", 
                            recipeId, ing.getIngredientId(), ing.getName(), ing.getAmountG(), ing.getCategory());
                    }
                    detailVO.setIngredientList(ingredientList);
                    log.info("食谱[{}]使用AI返回的食材数据，数量: {}", recipeId, ingredientList.size());
                } else {
                    log.warn("食谱[{}] AI返回的食材数据为空，使用数据库数据 - 食材数量: {}", recipeId, 
                        detailVO.getIngredientList() != null ? detailVO.getIngredientList().size() : 0);
                }

                List<WarningDTO> warnings = item.getWarnings();
                if (warnings != null && !warnings.isEmpty()) {
                    detailVO.setWarningTags(warnings.stream()
                            .map(w -> {
                                Map<String, Object> warnMap = new HashMap<>();
                                warnMap.put("memberId", w.getMemberId());
                                warnMap.put("roleName", w.getRoleName());
                                warnMap.put("color", w.getColor());
                                warnMap.put("reason", w.getReason());
                                return warnMap;
                            })
                            .collect(Collectors.toList()));
                }

                resultList.add(detailVO);
            }
        }

        if (resultList.isEmpty() && response.getModeABase() != null) {
            Long baseRecipeId = response.getModeABase().getRecipeId();
            if (baseRecipeId != null) {
                RecipeDetailVO baseVO = recipeService.getDetail(baseRecipeId);
                if (baseVO != null) {
                    resultList.add(baseVO);
                }
            }

            if (response.getModeAAddons() != null) {
                for (AIRecommendResponseDTO.RecipeDetailDTO addon : response.getModeAAddons().values()) {
                    if (addon != null && addon.getRecipeId() != null) {
                        RecipeDetailVO addonVO = recipeService.getDetail(addon.getRecipeId());
                        if (addonVO != null) {
                            resultList.add(addonVO); // 添加配菜
                        }
                    }
                }
            }
        }

        log.info("AI配餐方案生成完成，共 {} 道菜", resultList.size());
        return resultList;
    }

    @Override
    public RecipeDetailVO substituteRecipe(Long recipeId) {
        AppFamilyVO myFamily = appFamilyService.getMyFamily();
        if (myFamily == null || myFamily.getFamilyId() == null) {
            throw new BusinessException("请先创建家庭");
        }

        log.info("开始为家庭[{}]替换食谱[{}]", myFamily.getFamilyId(), recipeId);

        SubstituteResponseDTO response;
        try {
            response = pythonAiService.substituteRecipe(myFamily.getFamilyId(), recipeId);
        } catch (Exception e) {
            log.error("调用Python AI替换服务失败: {}", e.getMessage());
            throw new BusinessException("AI替换服务暂时不可用，请稍后再试");
        }

        if (response == null || response.getSubstituteRecipe() == null) {
            throw new BusinessException("未找到合适的替代食谱");
        }

        Long substituteId = response.getSubstituteRecipe().getRecipeId();
        RecipeDetailVO detailVO = recipeService.getDetail(substituteId);
        if (detailVO == null) {
            throw new BusinessException("替代食谱在本地数据库不存在");
        }

        log.info("食谱替换完成: {} -> {}", recipeId, substituteId);
        return detailVO;
    }

    private List<MemberProfileDTO> convertMembersToDTO(List<MemberProfileVO> members) {
        if (members == null || members.isEmpty()) {
            return new ArrayList<>();
        }

        return members.stream()
                .map(m -> MemberProfileDTO.builder()
                        .memberId(m.getId())
                        .roleName(m.getRoleName())
                        .gender(m.getGender())
                        .height(m.getHeight())
                        .weight(m.getWeight())
                        .activityLevel(m.getActivityLevel())
                        .specialStage(m.getSpecialStage())
                        .healthGoals(m.getHealthGoals())
                        .chronicDiseases(m.getChronicDiseases())
                        .allergens(m.getAllergens())
                        .religiousDiet(m.getReligiousDiet())
                        .cuisinePrefs(m.getCuisinePrefs())
                        .spicinessLevel(m.getSpicinessLevel())
                        .sweetnessLevel(m.getSweetnessLevel())
                        .saltinessLevel(m.getSaltinessLevel())
                        .pickyEatingList(m.getPickyEatingList())
                        .latestFbg(m.getLatestFbg())
                        .latestSbp(m.getLatestSbp())
                        .latestDbp(m.getLatestDbp())
                        .build())
                .collect(Collectors.toList());
    }
}
