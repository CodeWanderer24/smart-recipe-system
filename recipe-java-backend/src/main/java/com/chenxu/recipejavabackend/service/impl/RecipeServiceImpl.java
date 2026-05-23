package com.chenxu.recipejavabackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chenxu.recipejavabackend.dto.RecipeIngredientItemDTO;
import com.chenxu.recipejavabackend.dto.RecipeQueryDTO;
import com.chenxu.recipejavabackend.dto.RecipeSaveDTO;
import com.chenxu.recipejavabackend.dto.RecipeUpdateDTO;
import com.chenxu.recipejavabackend.entity.IngredientBase;
import com.chenxu.recipejavabackend.entity.Recipe;
import com.chenxu.recipejavabackend.entity.RecipeIngredientRel;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.IngredientBaseMapper;
import com.chenxu.recipejavabackend.mapper.RecipeIngredientRelMapper;
import com.chenxu.recipejavabackend.mapper.RecipeMapper;
import com.chenxu.recipejavabackend.service.IRecipeIngredientRelService;
import com.chenxu.recipejavabackend.service.IRecipeService;
import com.chenxu.recipejavabackend.vo.RecipeDetailVO;
import com.chenxu.recipejavabackend.vo.RecipeIngredientDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 食谱管理业务层实现类
 * <p>
 * 系统最核心的 Service，包含：
 * <ul>
 * <li><b>事务性级联保存/修改</b>：原子化写入 recipe + recipe_ingredient_rel 两张表</li>
 * <li><b>七维营养计算引擎</b>：基于各食材克数，按比例计算整道菜的营养汇总并自动打标</li>
 * <li><b>三表联查详情组装</b>：一次 SQL 获取食材用量和营养原数据，Java 层完成贡献值计算</li>
 * <li><b>级联删除</b>：先删关联，再删主表，数据库无孤儿记录</li>
 * </ul>
 * <p>
 * <b>营养阈值规则（论文设计依据）</b>：
 * <ul>
 * <li>总钠 > 2000mg → is_high_sodium = 1（WHO 推荐每日上限 2000mg）</li>
 * <li>任意食材 GI 值 > 70 → is_high_gi = 1（国际糖尿病联合会标准）</li>
 * </ul>
 *
 * @author chenxu
 * @see IRecipeService
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecipeServiceImpl extends ServiceImpl<RecipeMapper, Recipe>
        implements IRecipeService {

    private final IRecipeIngredientRelService relService;
    private final RecipeIngredientRelMapper relMapper;
    private final IngredientBaseMapper ingredientBaseMapper;

    // 营养阈值常量（便于后期调参）
    private static final BigDecimal HIGH_SODIUM_THRESHOLD = new BigDecimal("2000");
    private static final BigDecimal HIGH_GI_THRESHOLD = new BigDecimal("70");

    // =================== 写操作（全部带 @Transactional）===================

    /**
     * {@inheritDoc}
     * <p>
     * 事务保证：任意步骤异常 → 全部回滚，数据库不会出现"主表有，关联表无"的脏数据。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "cuisineTypes", allEntries = true)
    public void saveRecipe(RecipeSaveDTO dto) {
        // 1. 构建主表实体并保存（雪花ID自动回填至 entity.id）
        Recipe recipe = buildRecipeFromSaveDTO(dto);
        save(recipe);
        Long recipeId = recipe.getId();
        log.info("[食谱新增] 主表保存成功，ID: {}, 名称: {}", recipeId, recipe.getRecipeName());

        // 2. 批量保存食材关联（补填 recipeId）
        List<RecipeIngredientRel> relList = buildRelList(dto.getIngredientList(), recipeId);
        relService.saveBatch(relList);

        // 3. 营养计算并回写主表
        NutritionResult nutrition = calcNutrition(dto.getIngredientList());
        baseMapper.updateNutritionFlags(
                recipeId,
                nutrition.totalKcal,
                nutrition.isHighSodium,
                nutrition.isHighGi);
        log.info("[食谱新增] 营养计算完成 totalKcal={}, isHighSodium={}, isHighGi={}",
                nutrition.totalKcal, nutrition.isHighSodium, nutrition.isHighGi);
    }

    /**
     * {@inheritDoc}
     * <p>
     * 食材列表采用「先删后存」策略：删除旧的全部关联再重新批量插入，
     * 与逐条 compare-and-update 相比逻辑简单，且在食材数量较少时性能相近。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "cuisineTypes", allEntries = true)
    public void updateRecipe(RecipeUpdateDTO dto) {
        // 1. 校验食谱是否存在
        Recipe existing = getById(dto.getId());
        if (existing == null) {
            throw new BusinessException(400, "食谱不存在，ID: " + dto.getId());
        }

        // 2. 删除旧的食材关联
        relMapper.deleteByRecipeId(dto.getId());

        // 3. 重新批量插入新食材关联
        List<RecipeIngredientRel> relList = buildRelList(dto.getIngredientList(), dto.getId());
        relService.saveBatch(relList);

        // 4. 重新计算营养，一并写入主表实体（省去二次 updateNutritionFlags 调用）
        NutritionResult nutrition = calcNutrition(dto.getIngredientList());

        // 5. 构建主表实体，包含基础信息 + 营养计算结果，一次 updateById 完成所有字段更新
        Recipe recipe = buildRecipeFromUpdateDTO(dto);
        recipe.setTotalKcal(nutrition.totalKcal);
        recipe.setIsHighSodium(nutrition.isHighSodium);
        recipe.setIsHighGi(nutrition.isHighGi);
        updateById(recipe);
        log.info("[食谱修改] 成功，ID: {}, totalKcal={}", dto.getId(), nutrition.totalKcal);
    }

    /**
     * {@inheritDoc}
     * <p>
     * 删除顺序：先删关联表（防止外键约束报错），再删主表。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "cuisineTypes", allEntries = true)
    public void deleteRecipe(Long id) {
        // 1. 校验食谱是否存在
        Recipe existing = getById(id);
        if (existing == null) {
            throw new BusinessException(400, "食谱不存在或已被删除，ID: " + id);
        }
        // 2. 级联删除关联表
        relMapper.deleteByRecipeId(id);
        // 3. 删除主表
        removeById(id);
        log.info("[食谱删除] 成功，ID: {}, 名称: {}", id, existing.getRecipeName());
    }

    /**
     * {@inheritDoc}
     * <p>
     * 重新计算指定食谱的营养。用于食材基础营养值发生改变时，同步更新包含该食材的食谱冗余热量等信息。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recalculateRecipeNutrition(Long recipeId) {
        Recipe recipe = getById(recipeId);
        if (recipe == null)
            return;

        // 获取当前食谱的所有食材关联
        List<RecipeIngredientRel> rels = relMapper.selectByRecipeId(recipeId);

        // 构造 DTO 传递给已有的 calcNutrition 引擎
        List<RecipeIngredientItemDTO> itemList = rels.stream().map(rel -> {
            RecipeIngredientItemDTO item = new RecipeIngredientItemDTO();
            item.setIngredientId(rel.getIngredientId());
            item.setAmountG(rel.getAmountG());
            return item;
        }).collect(Collectors.toList());

        NutritionResult nutrition = calcNutrition(itemList);

        // 只要任一核心营养指发生变动，即回写主表
        if (!nutrition.totalKcal.equals(recipe.getTotalKcal()) ||
                !nutrition.isHighSodium.equals(recipe.getIsHighSodium()) ||
                !nutrition.isHighGi.equals(recipe.getIsHighGi())) {

            recipe.setTotalKcal(nutrition.totalKcal);
            recipe.setIsHighSodium(nutrition.isHighSodium);
            recipe.setIsHighGi(nutrition.isHighGi);
            updateById(recipe);
            log.info("[食谱级联修正] 食谱 {} ({}) 营养重算完成: kcal={}, sodium={}, gi={}",
                    recipeId, recipe.getRecipeName(), nutrition.totalKcal, nutrition.isHighSodium, nutrition.isHighGi);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "cuisineTypes", allEntries = true)
    public void updateRecipeStatus(Long id, Integer status) {
        Recipe recipe = getById(id);
        if (recipe == null) {
            throw new BusinessException(400, "食谱不存在，ID: " + id);
        }
        if (status != 0 && status != 1) {
            throw new BusinessException(400, "非法的状态值");
        }

        Recipe updateEntity = new Recipe();
        updateEntity.setId(id);
        updateEntity.setStatus(status);
        updateById(updateEntity);
        log.info("[食谱状态修改] 成功，ID: {}, 更新为状态: {}", id, status);
    }

    // =================== 读操作 ===================

    /**
     * {@inheritDoc}
     * <p>
     * 查询策略：
     * <ol>
     * <li>查主表获取基础信息</li>
     * <li>调用 {@code selectWithIngredientByRecipeId} 一次 SQL 三表联查</li>
     * <li>对每个食材 VO 调用 {@code calculateContributions()} 填充贡献值</li>
     * <li>Java 层遍历聚合出营养汇总面板</li>
     * <li>coverUrl 直接来自 recipe.cover_url，无封面则返回 null</li>
     * </ol>
     */
    @Override
    public RecipeDetailVO getDetail(Long id) {
        // 1. 查主表
        Recipe recipe = getById(id);
        if (recipe == null) {
            throw new BusinessException(400, "食谱不存在，ID: " + id);
        }

        // 2. 三表联查食材列表
        List<RecipeIngredientDetailVO> ingredientVOList = relMapper.selectWithIngredientByRecipeId(id);

        // 3. 计算每个食材的营养贡献值 + 补充过敏原（ingredientBase 已在 XML 中联查到了营养数，
        // allergenTags 是 JSON 字段无法通过简单 resultMap 映射，需二次查询补充）
        Set<String> allergenSet = new HashSet<>();
        BigDecimal totalProtein = BigDecimal.ZERO;
        BigDecimal totalFat = BigDecimal.ZERO;
        BigDecimal totalCarbs = BigDecimal.ZERO;
        BigDecimal totalSodium = BigDecimal.ZERO;
        BigDecimal totalPurine = BigDecimal.ZERO;
        BigDecimal maxGi = BigDecimal.ZERO;

        for (RecipeIngredientDetailVO vo : ingredientVOList) {
            // 计算本食材贡献值
            vo.calculateContributions();

            // 累加营养汇总
            totalProtein = addSafe(totalProtein, vo.getContributedProteinG());
            totalFat = addSafe(totalFat, vo.getContributedFatG());
            totalCarbs = addSafe(totalCarbs, vo.getContributedCarbsG());
            totalSodium = addSafe(totalSodium, vo.getContributedSodiumMg());
            totalPurine = addSafe(totalPurine, vo.getContributedPurineMg());

            // 取最大 GI 值
            if (vo.getGiValue() != null && vo.getGiValue().compareTo(maxGi) > 0) {
                maxGi = vo.getGiValue();
            }
        }

        // 提取所有涉及的食材 ID 集合，进行一次性批量查询以消除 N+1 性能问题
        Set<Long> ingredientIds = ingredientVOList.stream()
                .map(RecipeIngredientDetailVO::getIngredientId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        if (!ingredientIds.isEmpty()) {
            java.util.Map<Long, IngredientBase> ingredientMap = ingredientBaseMapper.selectBatchIds(ingredientIds)
                    .stream()
                    .collect(Collectors.toMap(IngredientBase::getId, ib -> ib));

            for (RecipeIngredientDetailVO vo : ingredientVOList) {
                if (vo.getIngredientId() != null) {
                    IngredientBase ib = ingredientMap.get(vo.getIngredientId());
                    if (ib != null) {
                        if (ib.getAllergenTags() != null) {
                            allergenSet.addAll(ib.getAllergenTags());
                        }
                        vo.setAllergenTags(ib.getAllergenTags());
                        vo.setReligiousTags(ib.getReligiousTags());
                    }
                }
            }
        }

        // 4. 组装 VO
        RecipeDetailVO vo = new RecipeDetailVO();
        vo.setId(recipe.getId());
        vo.setRecipeName(recipe.getRecipeName());
        // coverUrl 直接使用 recipe 表存储的 URL，无封面则 null
        vo.setCoverUrl(recipe.getCoverUrl());
        vo.setCuisineType(recipe.getCuisineType());
        vo.setSpicinessLevel(recipe.getSpicinessLevel());
        vo.setSweetnessLevel(recipe.getSweetnessLevel());
        vo.setSaltinessLevel(recipe.getSaltinessLevel());
        vo.setReqAppliance(recipe.getReqAppliance());
        vo.setPrepTimeMin(recipe.getPrepTimeMin());
        vo.setSuitSpecialStage(recipe.getSuitSpecialStage());
        vo.setDifficulty(recipe.getDifficulty());
        vo.setCookingSteps(recipe.getCookingSteps());
        vo.setIngredientList(ingredientVOList);
        vo.setStatus(recipe.getStatus());

        // 5. 填充汇总营养面板
        vo.setTotalKcal(recipe.getTotalKcal()); // 使用数据库冗余字段（已在保存时计算）
        vo.setTotalProteinG(totalProtein.setScale(2, RoundingMode.HALF_UP));
        vo.setTotalFatG(totalFat.setScale(2, RoundingMode.HALF_UP));
        vo.setTotalCarbsG(totalCarbs.setScale(2, RoundingMode.HALF_UP));
        vo.setTotalSodiumMg(totalSodium.setScale(2, RoundingMode.HALF_UP));
        vo.setTotalPurineMg(totalPurine.setScale(2, RoundingMode.HALF_UP));
        vo.setMaxGiValue(maxGi.setScale(1, RoundingMode.HALF_UP));
        vo.setIsHighSodium(recipe.getIsHighSodium());
        vo.setIsHighGi(recipe.getIsHighGi());
        vo.setAllergenSet(allergenSet);

        return vo;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IPage<Recipe> pageRecipes(int pageNo, int pageSize, String keyword, String cuisineType) {
        return baseMapper.selectPageByCondition(
                new Page<>(pageNo, pageSize),
                keyword,
                cuisineType);
    }

    /**
     * {@inheritDoc}
     * <p>
     * 委托 Mapper 层 XML 中的 {@code selectPageByQuery} 动态 SQL，
     * 支持难度、辣度上限、时间上限、热量范围、高钠/高GI标记、所需厨具筛选。
     * 所有查询字段均为可选，null 值在 XML 中通过 {@code <if>} 自动跳过。
     * 特殊处理：{@code reqAppliance = "NONE"} 会转为 {@code req_appliance IS NULL} 子句。
     *
     * @param query 多维度查询条件（含分页参数 pageNo / pageSize）
     */
    @Override
    public IPage<Recipe> pageRecipesByQuery(RecipeQueryDTO query) {
        log.info("[食谱多维查询] keyword={}, cuisineType={}, difficulty={}, maxSpicy={}, maxPrepTime={}, " +
                "minKcal={}, maxKcal={}, isHighSodium={}, isHighGi={}, reqAppliance={}",
                query.getKeyword(), query.getCuisineType(), query.getDifficulty(),
                query.getMaxSpicinessLevel(), query.getMaxPrepTime(),
                query.getMinKcal(), query.getMaxKcal(),
                query.getIsHighSodium(), query.getIsHighGi(), query.getReqAppliance());
        return baseMapper.selectPageByQuery(
                new Page<>(query.getPageNo(), query.getPageSize()),
                query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Cacheable(value = "cuisineTypes", key = "'all'")
    public List<String> listCuisineTypes() {
        LambdaQueryWrapper<Recipe> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(Recipe::getCuisineType)
                .isNotNull(Recipe::getCuisineType)
                .groupBy(Recipe::getCuisineType)
                .orderByAsc(Recipe::getCuisineType);
        return list(wrapper).stream()
                .map(Recipe::getCuisineType)
                .collect(Collectors.toList());
    }

    // =================== 私有工具方法 ===================

    /**
     * 核心营养计算引擎
     * <p>
     * 对每个食材条目：绝对营养值 = 每100g营养值 × (amountG / 100.0)
     * 阈值判断：钠 > 2000mg → 高钠；任意食材 GI > 70 → 高GI
     *
     * @param itemList 食材用量列表（来自 DTO）
     * @return 计算结果封装对象
     */
    private NutritionResult calcNutrition(List<RecipeIngredientItemDTO> itemList) {
        BigDecimal totalKcal = BigDecimal.ZERO;
        BigDecimal totalSodium = BigDecimal.ZERO;
        BigDecimal maxGi = BigDecimal.ZERO;

        for (RecipeIngredientItemDTO item : itemList) {
            IngredientBase ib = ingredientBaseMapper.selectById(item.getIngredientId());
            if (ib == null) {
                log.warn("[营养计算] 食材ID {} 不存在，跳过计算", item.getIngredientId());
                continue;
            }

            BigDecimal ratio = BigDecimal.valueOf(item.getAmountG())
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);

            if (ib.getEnergyKcal() != null) {
                totalKcal = totalKcal.add(ib.getEnergyKcal().multiply(ratio));
            }
            if (ib.getSodiumMg() != null) {
                totalSodium = totalSodium.add(ib.getSodiumMg().multiply(ratio));
            }
            if (ib.getGiValue() != null && ib.getGiValue().compareTo(maxGi) > 0) {
                maxGi = ib.getGiValue();
            }
        }

        NutritionResult result = new NutritionResult();
        result.totalKcal = totalKcal.setScale(0, RoundingMode.HALF_UP).intValue();
        result.isHighSodium = totalSodium.compareTo(HIGH_SODIUM_THRESHOLD) > 0 ? 1 : 0;
        result.isHighGi = maxGi.compareTo(HIGH_GI_THRESHOLD) > 0 ? 1 : 0;
        return result;
    }

    /**
     * 将 RecipeSaveDTO 中的食材列表转换为 RecipeIngredientRel 实体列表。
     *
     * @param itemList 食材用量 DTO 列表
     * @param recipeId 主表保存后得到的食谱 ID
     * @return 可直接 saveBatch 的实体列表
     */
    private List<RecipeIngredientRel> buildRelList(
            List<RecipeIngredientItemDTO> itemList, Long recipeId) {
        List<RecipeIngredientRel> list = new ArrayList<>();
        for (RecipeIngredientItemDTO item : itemList) {
            RecipeIngredientRel rel = new RecipeIngredientRel();
            rel.setRecipeId(recipeId);
            rel.setIngredientId(item.getIngredientId());
            rel.setAmountG(item.getAmountG());
            rel.setProcessMethod(item.getProcessMethod());
            rel.setIsSubstitutable(item.getIsSubstitutable() != null ? item.getIsSubstitutable() : 1);
            list.add(rel);
        }
        return list;
    }

    /**
     * 将 RecipeSaveDTO 映射为 Recipe 实体（不含营养计算字段，后续由引擎回填）。
     */
    private Recipe buildRecipeFromSaveDTO(RecipeSaveDTO dto) {
        Recipe recipe = new Recipe();
        recipe.setRecipeName(dto.getRecipeName());
        recipe.setCoverUrl(dto.getCoverUrl());
        recipe.setCuisineType(dto.getCuisineType());
        recipe.setSpicinessLevel(dto.getSpicinessLevel());
        recipe.setSweetnessLevel(dto.getSweetnessLevel());
        recipe.setSaltinessLevel(dto.getSaltinessLevel());

        // --- 修改这里：判断是否为空字符串，是则设为 null ---
        String reqAppliance = dto.getReqAppliance();
        if (reqAppliance != null && reqAppliance.isBlank()) {
            recipe.setReqAppliance(null);
        } else {
            recipe.setReqAppliance(reqAppliance);
        }
        // ----------------------------------------------

        recipe.setPrepTimeMin(dto.getPrepTimeMin());
        recipe.setSuitSpecialStage(dto.getSuitSpecialStage());
        recipe.setDifficulty(dto.getDifficulty());
        recipe.setCookingSteps(dto.getCookingSteps());
        return recipe;
    }

    /**
     * 将 RecipeUpdateDTO 映射为 Recipe 实体（含 id，供 updateById 使用）。
     */
    private Recipe buildRecipeFromUpdateDTO(RecipeUpdateDTO dto) {
        Recipe recipe = new Recipe();
        recipe.setId(dto.getId());
        recipe.setRecipeName(dto.getRecipeName());
        recipe.setCoverUrl(dto.getCoverUrl());
        recipe.setCuisineType(dto.getCuisineType());
        recipe.setSpicinessLevel(dto.getSpicinessLevel());
        recipe.setSweetnessLevel(dto.getSweetnessLevel());
        recipe.setSaltinessLevel(dto.getSaltinessLevel());
        recipe.setReqAppliance(dto.getReqAppliance());
        recipe.setPrepTimeMin(dto.getPrepTimeMin());
        recipe.setSuitSpecialStage(dto.getSuitSpecialStage());
        recipe.setDifficulty(dto.getDifficulty());
        recipe.setCookingSteps(dto.getCookingSteps());
        return recipe;
    }

    /**
     * 安全加法：任意一方为 null 则当作 0 处理（防止食材表营养字段为空时 NPE）。
     */
    private BigDecimal addSafe(BigDecimal accumulator, BigDecimal value) {
        return value != null ? accumulator.add(value) : accumulator;
    }

    /**
     * 营养计算引擎内部结果封装（私有内部类，仅供本类使用）。
     */
    private static class NutritionResult {
        Integer totalKcal;
        Integer isHighSodium;
        Integer isHighGi;
    }
}
