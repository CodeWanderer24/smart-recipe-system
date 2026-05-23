package com.chenxu.recipejavabackend.controller.app;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.entity.DailyNutritionStats;
import com.chenxu.recipejavabackend.mapper.DailyNutritionStatsMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping({"/api/app/stats", "/app/stats"})
@RequiredArgsConstructor
@Tag(name = "App-营养统计", description = "C端个人饮食营养汇总统计")
public class AppStatsController {

    private final DailyNutritionStatsMapper dailyNutritionStatsMapper;

    @GetMapping("/date")
    @SaCheckLogin
    @Operation(summary = "获取指定日期的营养摄入进度")
    public Result<DailyNutritionStats> getStatsByDate(@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date) {
        Long userId = StpUtil.getLoginIdAsLong();
        DailyNutritionStats stats = dailyNutritionStatsMapper.selectByUserAndDate(userId, date);
        if (stats == null) {
            stats = new DailyNutritionStats();
            stats.setUserId(userId);
            stats.setStatDate(date);
            stats.setTotalIntakeKcal(0);
            stats.setProteinIntake(BigDecimal.ZERO);
            stats.setFatIntake(BigDecimal.ZERO);
            stats.setCarbsIntake(BigDecimal.ZERO);
            stats.setTargetKcal(2000);
        }
        return Result.success(stats);
    }
}