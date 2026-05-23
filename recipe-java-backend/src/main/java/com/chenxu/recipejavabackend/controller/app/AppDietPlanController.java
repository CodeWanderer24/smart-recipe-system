package com.chenxu.recipejavabackend.controller.app;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.DietPlanSaveDTO;
import com.chenxu.recipejavabackend.service.IDietPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端小程序 - 食谱计划接口
 *
 * @author chenxu
 */
@RestController
@RequestMapping("/app/diet-plan")
@RequiredArgsConstructor
@Tag(name = "App-食谱计划", description = "C端食谱计划相关接口")
public class AppDietPlanController {

    private final IDietPlanService dietPlanService;

    /**
     * 保存今日食谱计划
     * <p>
     * 将AI推荐的食谱保存到diet_plan表中
     *
     * @param dto 食谱计划保存请求
     * @return 操作结果
     */
    @PostMapping("/save")
    @SaCheckLogin
    @Operation(summary = "保存今日食谱计划", description = "将AI推荐的食谱保存到数据库")
    public Result<Void> saveTodayDietPlan(@RequestBody DietPlanSaveDTO dto) {
        dietPlanService.saveTodayDietPlan(dto);
        return Result.success();
    }
}
