package com.chenxu.recipejavabackend.event;

import org.springframework.context.ApplicationEvent;

/**
 * 食材营养数据变更事件
 * <p>
 * 当食材的核心营养字段（如热量、钠含量、GI值）发生变更时触发。
 * 主要用于异步通知依赖该食材的模块（如食谱）重新计算营养总量。
 *
 * @author chenxu
 */
public class IngredientNutritionChangedEvent extends ApplicationEvent {

    private final Long ingredientId;

    public IngredientNutritionChangedEvent(Object source, Long ingredientId) {
        super(source);
        this.ingredientId = ingredientId;
    }

    public Long getIngredientId() {
        return ingredientId;
    }
}
