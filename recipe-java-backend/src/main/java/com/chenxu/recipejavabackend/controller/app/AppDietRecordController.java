package com.chenxu.recipejavabackend.controller.app;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.CheckinDTO;
import com.chenxu.recipejavabackend.entity.DietRecord;
import com.chenxu.recipejavabackend.service.IDietRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping({"/api/app/record", "/app/record"})
@RequiredArgsConstructor
@Tag(name = "App-饮食打卡", description = "C端饮食打卡相关接口")
public class AppDietRecordController {

    private final IDietRecordService dietRecordService;

    @PostMapping("/checkin")
    @SaCheckLogin
    @Operation(summary = "健康打卡", description = "记录用餐情况并获取积分奖励")
    public Result<Void> checkin(@RequestBody CheckinDTO dto) {
        dietRecordService.checkin(dto);
        return Result.success();
    }

    @GetMapping("/today")
    @SaCheckLogin
    @Operation(summary = "获取今日打卡记录")
    public Result<List<com.chenxu.recipejavabackend.vo.DietRecordVO>> getTodayRecords() {
        Long userId = cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong();
        return Result.success(dietRecordService.getRecordsByDate(userId, LocalDate.now()));
    }

    @GetMapping("/date")
    @SaCheckLogin
    @Operation(summary = "获取指定日期打卡记录")
    public Result<List<com.chenxu.recipejavabackend.vo.DietRecordVO>> getRecordsByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Long userId = cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong();
        return Result.success(dietRecordService.getRecordsByDate(userId, date));
    }

    private Long getCurrentUserId() {
        return cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong();
    }
}