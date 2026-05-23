package com.chenxu.recipejavabackend.service;

import com.chenxu.recipejavabackend.dto.DietPlanSaveDTO;

/**
 * 食谱计划服务接口
 *
 * @author chenxu
 */
public interface IDietPlanService {

    /**
     * 保存今日食谱计划
     * <p>
     * 将AI推荐的食谱保存到diet_plan表中
     *
     * @param dto 食谱计划保存请求
     */
    void saveTodayDietPlan(DietPlanSaveDTO dto);
}
