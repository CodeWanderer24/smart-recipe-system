package com.chenxu.recipejavabackend.event.listener;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chenxu.recipejavabackend.entity.RecipeIngredientRel;
import com.chenxu.recipejavabackend.event.IngredientNutritionChangedEvent;
import com.chenxu.recipejavabackend.mapper.RecipeIngredientRelMapper;
import com.chenxu.recipejavabackend.service.IRecipeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 食材事件监听器
 *
 * @author chenxu
 */
@Slf4j
@Component
// @EnableAsync
@RequiredArgsConstructor
public class IngredientEventListener {

    private final RecipeIngredientRelMapper relMapper;
    private final IRecipeService recipeService;

    /**
     * 异步监听食材营养变更事件
     * <p>
     * 业务逻辑：根据被修改的食材ID查找关联的所有食谱，并触发它们的营养重算。
     */
    @Async
    @EventListener
    public void handleIngredientNutritionChanged(IngredientNutritionChangedEvent event) {
        Long ingredientId = event.getIngredientId();
        log.info("[异步事件处理] 收到食材({})营养变更事件，开始同步依赖食谱...", ingredientId);

        // 1. 去关联表中查找包含该食材的所有食谱ID
        LambdaQueryWrapper<RecipeIngredientRel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RecipeIngredientRel::getIngredientId, ingredientId).select(RecipeIngredientRel::getRecipeId);
        List<Long> recipeIds = relMapper.selectList(wrapper).stream()
                .map(RecipeIngredientRel::getRecipeId)
                .distinct()
                .collect(Collectors.toList());

        if (recipeIds.isEmpty()) {
            log.info("[异步事件处理] 食材({})当前未被任何食谱使用，无需级联更新。", ingredientId);
            return;
        }

        // 2. 遍历触发重算（这里每个都是单独事务，保证即便某一条出错也不会阻塞其他食谱更新）
        log.info("[异步事件处理] 食材({})影响了 {} 个食谱，开始逐个派发修正...", ingredientId, recipeIds.size());
        for (Long recipeId : recipeIds) {
            try {
                recipeService.recalculateRecipeNutrition(recipeId);
            } catch (Exception e) {
                log.error("[异步事件处理] 食谱级联更新失败, recipeId: " + recipeId, e);
            }
        }
        log.info("[异步事件处理] 依赖食谱同步完成。");
    }
}
