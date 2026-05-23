package com.chenxu.recipejavabackend.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chenxu.recipejavabackend.dto.DietPlanSaveDTO;
import com.chenxu.recipejavabackend.entity.DietPlan;
import com.chenxu.recipejavabackend.entity.Family;
import com.chenxu.recipejavabackend.entity.FamilyMember;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.DietPlanMapper;
import com.chenxu.recipejavabackend.mapper.FamilyMapper;
import com.chenxu.recipejavabackend.mapper.FamilyMemberMapper;
import com.chenxu.recipejavabackend.service.IDietPlanService;
import com.chenxu.recipejavabackend.service.IShoppingListService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 食谱计划服务实现类
 *
 * @author chenxu
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DietPlanServiceImpl implements IDietPlanService {

    private final DietPlanMapper dietPlanMapper;
    private final FamilyMapper familyMapper;
    private final FamilyMemberMapper familyMemberMapper;
    private final IShoppingListService shoppingListService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveTodayDietPlan(DietPlanSaveDTO dto) {
        if (dto == null || dto.getRecipeIds() == null || dto.getRecipeIds().isEmpty()) {
            throw new BusinessException("食谱ID列表不能为空");
        }

        Long userId = StpUtil.getLoginIdAsLong();

        Family family = familyMapper.selectOne(
                new LambdaQueryWrapper<Family>()
                        .eq(Family::getCreatorId, userId)
                        .last("LIMIT 1")
        );

        if (family == null) {
            throw new BusinessException("用户未创建家庭");
        }

        LocalDate today = LocalDate.now();
        Long familyId = family.getId();
        Integer mealType = dto.getMealType() != null ? dto.getMealType() : 3;

        dietPlanMapper.delete(
                new LambdaQueryWrapper<DietPlan>()
                        .eq(DietPlan::getFamilyId, familyId)
                        .eq(DietPlan::getMealType, mealType)
                        .eq(DietPlan::getPlanDate, today)
        );

        List<Long> recipeIds = dto.getRecipeIds();
        DietPlan dietPlan = new DietPlan();
        dietPlan.setFamilyId(familyId);
        dietPlan.setRecipeIdsJson(recipeIds);
        dietPlan.setMealType(mealType);
        dietPlan.setPlanDate(today);
        dietPlan.setStatus(0);
        dietPlan.setTotalKcal(dto.getTotalKcal() != null ? dto.getTotalKcal() : 0);

        dietPlanMapper.insert(dietPlan);

        log.info("用户[{}]的家庭[{}]今日{}食谱计划已保存，共{}道菜",
                userId, familyId, getMealTypeName(mealType), recipeIds.size());

        List<FamilyMember> members = familyMemberMapper.selectByFamilyId(familyId);
        int familySize = members != null ? members.size() : 1;

        List<DietPlan> allTodayPlans = dietPlanMapper.selectList(
                new LambdaQueryWrapper<DietPlan>()
                        .eq(DietPlan::getFamilyId, familyId)
                        .eq(DietPlan::getPlanDate, today)
                        .orderByAsc(DietPlan::getMealType)
        );
        List<Long> allRecipeIds = allTodayPlans.stream()
                .flatMap(plan -> plan.getRecipeIdsJson() != null ? plan.getRecipeIdsJson().stream() : java.util.stream.Stream.empty())
                .distinct()
                .collect(java.util.stream.Collectors.toList());

        if (!allRecipeIds.isEmpty()) {
            log.info("[餐单确认联动] 开始异步生成购物清单，家庭: {}, 人数: {}, 食谱数: {}",
                    familyId, familySize, allRecipeIds.size());
            shoppingListService.generateShoppingListAsync(familyId, allRecipeIds, familySize, 2, today);
        }
    }

    /**
     * 获取餐别名称
     */
    private String getMealTypeName(Integer mealType) {
        return switch (mealType) {
            case 1 -> "早餐";
            case 2 -> "午餐";
            case 3 -> "晚餐";
            default -> "餐";
        };
    }
}
