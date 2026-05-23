package com.chenxu.recipejavabackend.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chenxu.recipejavabackend.dto.ShoppingItemDTO;
import com.chenxu.recipejavabackend.entity.FamilyMember;
import com.chenxu.recipejavabackend.entity.IngredientBase;
import com.chenxu.recipejavabackend.entity.Recipe;
import com.chenxu.recipejavabackend.entity.RecipeIngredientRel;
import com.chenxu.recipejavabackend.entity.ShoppingList;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.FamilyMemberMapper;
import com.chenxu.recipejavabackend.mapper.IngredientBaseMapper;
import com.chenxu.recipejavabackend.mapper.RecipeIngredientRelMapper;
import com.chenxu.recipejavabackend.mapper.RecipeMapper;
import com.chenxu.recipejavabackend.mapper.ShoppingListMapper;
import com.chenxu.recipejavabackend.service.IShoppingListService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShoppingListServiceImpl extends ServiceImpl<ShoppingListMapper, ShoppingList>
        implements IShoppingListService {

    private final RecipeIngredientRelMapper recipeIngredientRelMapper;
    private final IngredientBaseMapper ingredientBaseMapper;
    private final FamilyMemberMapper familyMemberMapper;
    private final ObjectMapper objectMapper;
    // ⭐ 注入 RecipeMapper，用于查出具体菜名进行食材溯源
    private final RecipeMapper recipeMapper;

    private static final int DEFAULT_STANDARD_SERVINGS = 2;
    private static final Map<String, String> CATEGORY_TO_MARKET_AREA = new HashMap<>();
    private final com.chenxu.recipejavabackend.mapper.FamilyMapper familyMapper;


    static {
        CATEGORY_TO_MARKET_AREA.put("肉类", "生鲜区");
        CATEGORY_TO_MARKET_AREA.put("禽类", "生鲜区");
        CATEGORY_TO_MARKET_AREA.put("海鲜", "水产区");
        CATEGORY_TO_MARKET_AREA.put("蔬菜", "蔬菜区");
        CATEGORY_TO_MARKET_AREA.put("水果", "水果区");
        CATEGORY_TO_MARKET_AREA.put("蛋类", "生鲜区");
        CATEGORY_TO_MARKET_AREA.put("奶制品", "奶制品区");
        CATEGORY_TO_MARKET_AREA.put("粮油", "粮油区");
        CATEGORY_TO_MARKET_AREA.put("调味品", "调味区");
        CATEGORY_TO_MARKET_AREA.put("调料", "调味区");
        CATEGORY_TO_MARKET_AREA.put("其他", "杂货区");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ShoppingList getLatestShoppingList(Long familyId) {
        LambdaQueryWrapper<ShoppingList> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ShoppingList::getFamilyId, familyId)
                .eq(ShoppingList::getStatus, 0)
                .orderByDesc(ShoppingList::getCreateTime)
                .last("LIMIT 1");

        ShoppingList list = this.getOne(queryWrapper);

        if (list == null) {
            list = new ShoppingList();
            list.setFamilyId(familyId);
            list.setPlanDate(LocalDate.now());
            list.setStatus(0);

            List<Map<String, Object>> mockItems = new ArrayList<>();
            mockItems.add(createMockItem("鸡胸肉", "300g", "MEAT", 0));
            mockItems.add(createMockItem("精品肥牛", "500g", "MEAT", 0));
            mockItems.add(createMockItem("新鲜西兰花", "1棵", "VEG", 0));
            mockItems.add(createMockItem("大番茄", "4个", "VEG", 0));
            mockItems.add(createMockItem("金针菇", "1把", "VEG", 0));
            mockItems.add(createMockItem("老抽", "1瓶", "OTHER", 0));
            mockItems.add(createMockItem("黑胡椒碎", "1罐", "OTHER", 0));

            list.setItemsJson(mockItems);
            this.save(list);
        }

        return list;
    }

    private Map<String, Object> createMockItem(String name, String amount, String category, int status) {
        Map<String, Object> item = new HashMap<>();
        item.put("name", name);
        item.put("amount", amount);
        item.put("category", category);
        item.put("status", status);
        return item;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleItemStatus(Long listId, int itemIndex, int newStatus) {
        ShoppingList list = this.getById(listId);
        if (list == null) {
            throw new BusinessException(404, "该购物清单不存在");
        }

        // ⭐ 修复权限校验逻辑：通过当前登录的 userId 去查他对应的 familyId
        Long userId = StpUtil.getLoginIdAsLong();
        com.chenxu.recipejavabackend.entity.Family family = familyMapper.selectOne(
                new LambdaQueryWrapper<com.chenxu.recipejavabackend.entity.Family>()
                        .eq(com.chenxu.recipejavabackend.entity.Family::getCreatorId, userId)
                        .last("LIMIT 1")
        );

        if (family == null || !list.getFamilyId().equals(family.getId())) {
            throw new BusinessException(403, "无权操作该清单");
        }

        Object itemsObj = list.getItemsJson();
        if (itemsObj instanceof List) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> itemsList = (List<Map<String, Object>>) itemsObj;

            if (itemIndex >= 0 && itemIndex < itemsList.size()) {
                // Map<String, Object> item = itemsList.get(itemIndex);
                // item.put("status", newStatus);

                ShoppingList updateEntity = new ShoppingList();
                updateEntity.setId(list.getId());
                updateEntity.setItemsJson(itemsList);
                this.updateById(updateEntity);
            } else {
                throw new BusinessException(400, "非法的食材索引");
            }
        }
    }

    @Override
    @Async
    public void generateShoppingListAsync(Long familyId, List<Long> recipeIds, int familySize,
                                          int standardServings, LocalDate planDate) {
        try {
            log.info("[异步购物清单生成] 开始为家庭[{}]生成购物清单，食谱数量: {}，人数: {}", familyId, recipeIds.size(), familySize);
            long startTime = System.currentTimeMillis();

            generateShoppingList(familyId, recipeIds, familySize, standardServings, planDate);

            long costTime = System.currentTimeMillis() - startTime;
            log.info("[异步购物清单生成] 完成，耗时: {}ms", costTime);
        } catch (Exception e) {
            log.error("[异步购物清单生成] 失败，家庭ID: " + familyId, e);
        }
    }

        @Override
    @Transactional(rollbackFor = Exception.class)
    public ShoppingList generateShoppingList(Long familyId, List<Long> recipeIds, int familySize,
                                             int standardServings, LocalDate planDate) {
        // 参数校验：食谱ID列表不能为空
        if (recipeIds == null || recipeIds.isEmpty()) {
            throw new BusinessException("食谱ID列表不能为空");
        }

        // 计算份量转换系数：根据实际家庭人数与标准份数的比例调整食材用量
        int actualServings = standardServings > 0 ? standardServings : DEFAULT_STANDARD_SERVINGS;
        double conversionFactor = (double) familySize / actualServings;

        // 第一步：从数据库中查询所有选中食谱关联的食材信息
        List<RecipeIngredientRel> allIngredients = recipeIngredientRelMapper.selectByRecipeIds(recipeIds);

        // 第二步：查询这些食谱的详细信息，构建 ID 到名称的映射字典，用于后续食材溯源
        List<Recipe> recipes = recipeMapper.selectBatchIds(recipeIds);
        Map<Long, String> recipeNameMap = recipes.stream()
                .collect(Collectors.toMap(Recipe::getId, Recipe::getRecipeName));

        // 第三步：按食材ID分组，将同一个食材在不同食谱中的使用记录聚合在一起
        // 例如：鸡胸肉可能在"宫保鸡丁"和"水煮鸡胸"中都用到了，需要合并计算总量
        Map<Long, List<RecipeIngredientRel>> groupedByIngredient = allIngredients.stream()
                .collect(Collectors.groupingBy(RecipeIngredientRel::getIngredientId));

        // 第四步：提取所有唯一的食材ID，批量查询食材基础信息（名称、分类等）
        List<Long> ingredientIds = new ArrayList<>(groupedByIngredient.keySet());
        Map<Long, IngredientBase> ingredientBaseMap = ingredientBaseMapper.selectBatchIds(ingredientIds).stream()
                .collect(Collectors.toMap(IngredientBase::getId, ing -> ing));

        // 创建列表用于存储聚合后的购物项
        List<ShoppingItemDTO> aggregatedItems = new ArrayList<>();

        // 第五步：遍历每个食材，计算总用量并构建购物项
        for (Map.Entry<Long, List<RecipeIngredientRel>> entry : groupedByIngredient.entrySet()) {
            Long ingredientId = entry.getKey();
            List<RecipeIngredientRel> rels = entry.getValue();

            // 获取食材基础信息，如果不存在则跳过（数据一致性保护）
            IngredientBase ingredientBase = ingredientBaseMap.get(ingredientId);
            if (ingredientBase == null) {
                continue;
            }

            // 计算该食材在所有选中食谱中的总用量（单位：克）
            int totalAmountG = rels.stream()
                    .mapToInt(rel -> rel.getAmountG() != null ? rel.getAmountG() : 0)
                    .sum();

            // 根据家庭人数调整用量：原始用量 × 转换系数
            // 例如：标准2人份需要300g，现在4人吃，则需要 300 × (4/2) = 600g
            double convertedAmount = totalAmountG * conversionFactor;
            // 四舍五入保留一位小数，避免出现过长的浮点数
            double roundedAmount = Math.round(convertedAmount * 10.0) / 10.0;

            // 格式化用量字符串：自动转换为合适的单位（g 或 kg）
            // 例如：500g 显示为 "500g"，1500g 显示为 "1.5kg"
            String amountStr = formatAmount(roundedAmount);

            // 根据食材分类确定超市购买区域，方便用户购物时快速定位
            // 例如："肉类" → "生鲜区"，"蔬菜" → "蔬菜区"
            String marketArea = CATEGORY_TO_MARKET_AREA.getOrDefault(
                    ingredientBase.getCategory(),
                    CATEGORY_TO_MARKET_AREA.getOrDefault("其他", "杂货区")
            );

            // 第六步：食材溯源 - 找出这个食材被用在了哪些菜谱中
            // 通过 stream 去重，避免同一道菜重复出现
            List<String> relatedRecipeNames = rels.stream()
                    .map(rel -> recipeNameMap.get(rel.getRecipeId()))
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            // 第七步：构建购物项DTO对象，包含所有前端需要的信息
            ShoppingItemDTO item = ShoppingItemDTO.builder()
                    .id(ingredientId)
                    .name(ingredientBase.getName())      // 食材名称
                    .amount(amountStr)                   // 格式化后的用量字符串
                    .amountValue(roundedAmount)          // 数值形式的用量（用于排序或计算）
                    .unit("g")                           // 单位
                    .category(ingredientBase.getCategory()) // 食材分类
                    .subCategory(null)                   // 子分类（暂不使用）
                    .status(0)                           // 初始状态：0=未购买
                    .marketArea(marketArea)              // 超市区域
                    .relatedRecipes(relatedRecipeNames)  // 关联的菜谱列表（用途说明）
                    .build();

            // 将构建好的购物项添加到列表中
            aggregatedItems.add(item);
        }

        // 第八步：对购物清单进行智能排序，优化购物体验
        // 排序规则：先按超市区域 → 再按食材分类 → 最后按名称
        // 这样用户在超市可以按区域集中购买，提高效率
        aggregatedItems.sort(Comparator
                .comparing(ShoppingItemDTO::getMarketArea)
                .thenComparing(ShoppingItemDTO::getCategory)
                .thenComparing(ShoppingItemDTO::getName));

        // 第九步：将DTO列表转换为Map列表，准备持久化到数据库的JSON字段
        List<Map<String, Object>> itemsJson = aggregatedItems.stream()
                .map(this::convertToMap)
                .collect(Collectors.toList());

        // 第十步：删除该家庭在指定日期的旧购物清单（如果存在）
        // 保证同一天只有一份购物清单，避免数据冗余
        LambdaQueryWrapper<ShoppingList> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(ShoppingList::getFamilyId, familyId)
                .eq(ShoppingList::getPlanDate, planDate);
        this.remove(deleteWrapper);

        // 第十一步：创建新的购物清单实体并保存到数据库
        ShoppingList shoppingList = new ShoppingList();
        shoppingList.setFamilyId(familyId);           // 关联家庭ID
        shoppingList.setPlanDate(planDate);           // 计划日期
        shoppingList.setStatus(0);                    // 状态：0=进行中
        shoppingList.setItemsJson(itemsJson);         // 设置购物项JSON数据
        this.save(shoppingList);

        // 返回生成的购物清单对象
        return shoppingList;
    }


    // 转换 Map 的方法，加入 relatedRecipes 映射
    private Map<String, Object> convertToMap(ShoppingItemDTO item) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", item.getId());
        map.put("name", item.getName());
        map.put("amount", item.getAmount());
        map.put("amountValue", item.getAmountValue());
        map.put("unit", item.getUnit());
        map.put("category", item.getCategory());
        map.put("subCategory", item.getSubCategory());
        map.put("status", item.getStatus());
        map.put("marketArea", item.getMarketArea());
        map.put("relatedRecipes", item.getRelatedRecipes()); // ⭐ 将关联菜谱持久化到 JSON 中
        return map;
    }

    private String formatAmount(double amount) {
        if (amount >= 1000) {
            double kg = amount / 1000.0;
            if (kg == Math.floor(kg) && !Double.isInfinite(kg)) {
                return (int) kg + "kg";
            }
            return String.format("%.1fkg", kg);
        } else {
            if (amount == Math.floor(amount) && !Double.isInfinite(amount)) {
                return (int) amount + "g";
            }
            return String.format("%.0fg", amount);
        }
    }

    @Override
    public ShoppingList getTodayShoppingList(Long familyId) {
        // 使用 getOne + LambdaQueryWrapper 触发 JSON 的反序列化解析
        return this.getOne(new LambdaQueryWrapper<ShoppingList>()
                .eq(ShoppingList::getFamilyId, familyId)
                .eq(ShoppingList::getPlanDate, LocalDate.now())
                .last("LIMIT 1"));
    }

    @Override
    public ShoppingList getShoppingListByDate(Long familyId, LocalDate planDate) {
        return this.getOne(new LambdaQueryWrapper<ShoppingList>()
                .eq(ShoppingList::getFamilyId, familyId)
                .eq(ShoppingList::getPlanDate, planDate)
                .last("LIMIT 1"));
    }

    @Override
    public List<ShoppingItemDTO> getAggregatedItems(Long familyId) {
        ShoppingList list = getTodayShoppingList(familyId);
        if (list == null) {
            return new ArrayList<>();
        }

        Object itemsObj = list.getItemsJson();
        if (itemsObj == null) {
            return new ArrayList<>();
        }

        try {
            String jsonStr;
            if (itemsObj instanceof String) {
                jsonStr = (String) itemsObj;
            } else {
                jsonStr = objectMapper.writeValueAsString(itemsObj);
            }

            return objectMapper.readValue(jsonStr, new TypeReference<List<ShoppingItemDTO>>() {});
        } catch (JsonProcessingException e) {
            log.error("[购物清单] JSON解析失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public int getFamilySize(Long familyId) {
        try {
            List<FamilyMember> members = familyMemberMapper.selectByFamilyId(familyId);
            return members != null && !members.isEmpty() ? members.size() : 1;
        } catch (Exception e) {
            log.warn("[购物清单] 获取家庭人数失败，使用默认值1，家庭ID: {}", familyId);
            return 1;
        }
    }
}