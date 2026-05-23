package com.chenxu.recipejavabackend.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chenxu.recipejavabackend.dto.CheckinDTO;
import com.chenxu.recipejavabackend.entity.*;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.*;
import com.chenxu.recipejavabackend.service.IDietRecordService;
import com.chenxu.recipejavabackend.service.IRecipeService;
import com.chenxu.recipejavabackend.vo.RecipeDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DietRecordServiceImpl implements IDietRecordService {

    private final DietRecordMapper dietRecordMapper;
    private final UserPointsBadgeMapper userPointsBadgeMapper;
    private final DietPlanMapper dietPlanMapper;
    private final FamilyMapper familyMapper;
    private final FamilyMemberMapper familyMemberMapper;

    // 【新增注入】用于获取食谱的三大宏量营养素和更新每日统计表
    private final IRecipeService recipeService;
    private final DailyNutritionStatsMapper dailyNutritionStatsMapper;

    private static final int CHECKIN_POINTS = 10;
    //注入recipemapper
    private final RecipeMapper recipeMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkin(CheckinDTO dto) {
        if (dto == null) {
            throw new BusinessException("打卡数据不能为空");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        Integer mealType = dto.getMealType();
        Long recipeId = dto.getRecipeId();
        BigDecimal intakePortion = dto.getIntakePortion() != null ? dto.getIntakePortion() : BigDecimal.ONE;

        if (mealType == null) throw new BusinessException("餐别不能为空");
        if (recipeId == null) throw new BusinessException("食谱ID不能为空");

        Family family = familyMapper.selectOne(
                new LambdaQueryWrapper<Family>().eq(Family::getCreatorId, userId).last("LIMIT 1")
        );
        if (family == null) throw new BusinessException("用户未创建家庭");

        // 1. 获取食谱完整详情（包含预计算好的总热量、蛋白质、脂肪、碳水）
        RecipeDetailVO recipeDetail = recipeService.getDetail(recipeId);
        if (recipeDetail == null) throw new BusinessException("食谱不存在");

        int realKcal = calculateRealKcal(recipeDetail.getTotalKcal(), intakePortion);

        // 2. 保存打卡流水记录
        DietRecord record = new DietRecord();
        record.setUserId(userId);
        record.setFamilyId(family.getId());
        record.setMealDate(LocalDate.now());
        record.setMealType(mealType);
        record.setRecipeId(recipeId);
        record.setIntakePortion(intakePortion);
        record.setRealKcal(realKcal);
        dietRecordMapper.insert(record);

        // 3. 发放打卡积分奖励
        UserPointsBadge pointsBadge = userPointsBadgeMapper.selectByUserId(userId);
        if (pointsBadge == null) {
            pointsBadge = new UserPointsBadge();
            pointsBadge.setUserId(userId);
            pointsBadge.setPointsBalance(CHECKIN_POINTS);
            pointsBadge.setLastCheckinDate(LocalDate.now());
            userPointsBadgeMapper.insert(pointsBadge);
        } else {
            userPointsBadgeMapper.addPoints(userId, CHECKIN_POINTS);
            pointsBadge.setLastCheckinDate(LocalDate.now());
            userPointsBadgeMapper.updateById(pointsBadge);
        }

        // 4. 更新餐单执行状态为"已完成"
        LambdaQueryWrapper<DietPlan> planWrapper = new LambdaQueryWrapper<>();
        planWrapper.eq(DietPlan::getFamilyId, family.getId())
                .eq(DietPlan::getPlanDate, LocalDate.now())
                .eq(DietPlan::getMealType, mealType);
        DietPlan plan = dietPlanMapper.selectOne(planWrapper);
        if (plan != null) {
            plan.setStatus(1);
            dietPlanMapper.updateById(plan);
        }

        // ==========================================
        // 5. 【核心修复】累加更新每日营养摄入统计表
        // ==========================================
        BigDecimal realProtein = recipeDetail.getTotalProteinG().multiply(intakePortion).setScale(2, RoundingMode.HALF_UP);
        BigDecimal realFat = recipeDetail.getTotalFatG().multiply(intakePortion).setScale(2, RoundingMode.HALF_UP);
        BigDecimal realCarbs = recipeDetail.getTotalCarbsG().multiply(intakePortion).setScale(2, RoundingMode.HALF_UP);

        LocalDate today = LocalDate.now();
        // 尝试原子累加
        int updatedRows = dailyNutritionStatsMapper.addNutritionByUserAndDate(
                userId, today, realKcal, realProtein, realFat, realCarbs);

        // 如果返回 0，说明今天还没创建过统计记录，需要 INSERT
        if (updatedRows == 0) {
            DailyNutritionStats stats = new DailyNutritionStats();
            stats.setUserId(userId);
            stats.setStatDate(today);
            stats.setTotalIntakeKcal(realKcal);
            stats.setProteinIntake(realProtein);
            stats.setFatIntake(realFat);
            stats.setCarbsIntake(realCarbs);

            // 简单估算目标热量（如果有成员信息则按体重*30估算，否则默认 2000）
            FamilyMember member = familyMemberMapper.selectByUserId(userId);
            int targetKcal = (member != null && member.getWeight() != null)
                    ? member.getWeight().multiply(new BigDecimal("30")).intValue()
                    : 2000;
            stats.setTargetKcal(targetKcal);

            dailyNutritionStatsMapper.insert(stats);
        }

        log.info("[健康打卡] 用户[{}]打卡成功，摄入 {}% 的{}，热量:{}kcal，获得积分:+{}",
                userId, intakePortion.multiply(new BigDecimal("100")).intValue(), recipeDetail.getRecipeName(), realKcal, CHECKIN_POINTS);
    }

    @Override
    public List<com.chenxu.recipejavabackend.vo.DietRecordVO> getRecordsByDate(Long userId, LocalDate mealDate) {
        List<DietRecord> records = dietRecordMapper.selectByUserAndDate(userId, mealDate);
        if (records == null || records.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        // 提取所有的 recipeId 批量查询食谱（解决 N+1 问题）
        java.util.Set<Long> recipeIds = records.stream()
                .map(DietRecord::getRecipeId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());

        java.util.Map<Long, Recipe> recipeMap = new java.util.HashMap<>();
        if (!recipeIds.isEmpty()) {
            recipeMap = recipeMapper.selectBatchIds(recipeIds).stream()
                    .collect(java.util.stream.Collectors.toMap(Recipe::getId, r -> r));
        }

        final java.util.Map<Long, Recipe> finalRecipeMap = recipeMap;
        return records.stream().map(r -> {
            com.chenxu.recipejavabackend.vo.DietRecordVO vo = new com.chenxu.recipejavabackend.vo.DietRecordVO();
            org.springframework.beans.BeanUtils.copyProperties(r, vo);

            // 拼接菜名和图片
            if (r.getRecipeId() != null) {
                Recipe recipe = finalRecipeMap.get(r.getRecipeId());
                if (recipe != null) {
                    vo.setRecipeName(recipe.getRecipeName());
                    vo.setCoverUrl(recipe.getCoverUrl());
                }
            }
            return vo;
        }).collect(java.util.stream.Collectors.toList());
    }

    @Override
    public int calculateRealKcal(Integer totalKcal, BigDecimal intakePortion) {
        if (totalKcal == null || totalKcal <= 0) return 0;
        if (intakePortion == null || intakePortion.compareTo(BigDecimal.ZERO) <= 0) return 0;
        return BigDecimal.valueOf(totalKcal)
                .multiply(intakePortion)
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
    }
}