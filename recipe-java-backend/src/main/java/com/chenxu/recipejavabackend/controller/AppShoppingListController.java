package com.chenxu.recipejavabackend.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.ShoppingItemDTO;
import com.chenxu.recipejavabackend.entity.Family;
import com.chenxu.recipejavabackend.entity.ShoppingList;
import com.chenxu.recipejavabackend.mapper.FamilyMapper;
import com.chenxu.recipejavabackend.service.IShoppingListService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 购物清单 C 端控制器
 *
 * @author chenxu
 */
@Tag(name = "App 端 - 购物清单模块", description = "APP端专属接口，查询和勾选买菜状态")
@RestController
@RequestMapping({"/app/shopping-list", "/shopping-list"})
@RequiredArgsConstructor
public class AppShoppingListController {

    private final IShoppingListService shoppingListService;
    private final FamilyMapper familyMapper;

    /**
     * 获取当前登录用户的家庭ID
     * @return 家庭ID，如果用户未创建家庭则返回null
     */
    private Long getCurrentFamilyId() {
        Long userId = StpUtil.getLoginIdAsLong();
        Family family = familyMapper.selectOne(
                new LambdaQueryWrapper<Family>()
                        .eq(Family::getCreatorId, userId)
                        .last("LIMIT 1")
        );
        return family != null ? family.getId() : null;
    }

    @Operation(summary = "获取当前最新购物清单", description = "如果没有则自动模拟生成一个带有各种分类的食材列表用于体验")
    @GetMapping("/latest")
    public Result<ShoppingList> getLatestList() {
        Long familyId = getCurrentFamilyId();
        if (familyId == null || familyId <= 0) {
            return Result.fail(400, "当前用户未创建家庭，无法查看购物清单");
        }

        ShoppingList list = shoppingListService.getLatestShoppingList(familyId);
        return Result.success(list);
    }

    @Operation(summary = "获取今日购物清单", description = "根据当日餐单生成的购物清单，按超市区域分类")
    @GetMapping("/today")
    public Result<ShoppingList> getTodayList() {
        Long familyId = getCurrentFamilyId();
        if (familyId == null || familyId <= 0) {
            return Result.fail(400, "当前用户未创建家庭，无法查看购物清单");
        }

        ShoppingList list = shoppingListService.getTodayShoppingList(familyId);
        if (list == null) {
            return Result.fail(404, "今日暂无购物清单，请先确认餐单");
        }
        return Result.success(list);
    }

    @Operation(summary = "获取指定日期的购物清单")
    @GetMapping("/date")
    public Result<ShoppingList> getListByDate(
            @Parameter(description = "计划日期")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate planDate) {
        Long familyId = getCurrentFamilyId();
        if (familyId == null || familyId <= 0) {
            return Result.fail(400, "当前用户未创建家庭，无法查看购物清单");
        }

        ShoppingList list = shoppingListService.getShoppingListByDate(familyId, planDate);
        if (list == null) {
            return Result.fail(404, "该日期暂无购物清单");
        }
        return Result.success(list);
    }

    @Operation(summary = "获取聚合后的购物清单（按超市区域分类）", description = "返回结构化的购物清单，包含按marketArea分组的食材列表")
    @GetMapping("/aggregated")
    public Result<List<ShoppingItemDTO>> getAggregatedItems() {
        Long familyId = getCurrentFamilyId();
        if (familyId == null || familyId <= 0) {
            return Result.fail(400, "当前用户未创建家庭，无法查看购物清单");
        }

        List<ShoppingItemDTO> items = shoppingListService.getAggregatedItems(familyId);
        return Result.success(items);
    }

    @Operation(summary = "切换食材列表中的一项为 已买/未买 状态", description = "直接通过序号(index)去反转勾选框")
    @PostMapping("/toggle")
    public Result<Void> toggleItemStatus(
            @Parameter(description = "清单的ID") @RequestParam Long listId,
            @Parameter(description = "食材在 JSON 集合中的下标", example = "0") @RequestParam int itemIndex,
            @Parameter(description = "目标状态: 0=未买, 1=已买", example = "1") @RequestParam int newStatus) {

        shoppingListService.toggleItemStatus(listId, itemIndex, newStatus);
        return Result.success();
    }

    @Operation(summary = "根据选中的菜谱生成购物清单", description = "接收选中的菜谱ID列表，生成并返回购物清单（智能合并相同食材）")
    @PostMapping("/generate")
    public Result<ShoppingList> generateShoppingList(
            @Parameter(description = "选中的菜谱ID列表") @RequestBody List<Long> recipeIds) {
        Long familyId = getCurrentFamilyId();
        if (familyId == null || familyId <= 0) {
            return Result.fail(400, "当前用户未创建家庭，无法生成购物清单");
        }

        if (recipeIds == null || recipeIds.isEmpty()) {
            return Result.fail(400, "请至少选择一道菜");
        }

        // 获取家庭成员数量
        int familySize = shoppingListService.getFamilySize(familyId);

        // 生成购物清单
        ShoppingList shoppingList = shoppingListService.generateShoppingList(
                familyId, recipeIds, familySize, 2, LocalDate.now());

        return Result.success(shoppingList);
    }
}
