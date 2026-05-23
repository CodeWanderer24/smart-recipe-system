package com.chenxu.recipejavabackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chenxu.recipejavabackend.dto.IngredientAddDTO;
import com.chenxu.recipejavabackend.dto.IngredientQueryDTO;
import com.chenxu.recipejavabackend.dto.IngredientUpdateDTO;
import com.chenxu.recipejavabackend.entity.IngredientBase;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.event.IngredientNutritionChangedEvent;
import com.chenxu.recipejavabackend.mapper.IngredientBaseMapper;
import com.chenxu.recipejavabackend.service.IIngredientService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 食材管理业务层实现类
 * <p>
 * 继承 {@link ServiceImpl} 获得 MyBatis-Plus 完整 CRUD 能力，所有业务校验、
 * 数据转换和日志记录均封装于此，Controller 层无任何业务判断。
 * <p>
 * 核心业务规则：
 * <ul>
 * <li><b>名称唯一性</b>：新增时全局唯一；修改时排除自身 ID 后仍唯一</li>
 * <li><b>营养值合法性</b>：由 DTO 的 {@code @DecimalMin} 注解在入口处拦截</li>
 * <li><b>JSON 字段处理</b>：实体类已配置 {@code JacksonTypeHandler}，ORM 层自动序列化/反序列化</li>
 * </ul>
 *
 * @author chenxu
 * @see IIngredientService
 */
@Slf4j
@Service
public class IngredientServiceImpl extends ServiceImpl<IngredientBaseMapper, IngredientBase>
        implements IIngredientService {

    private final ApplicationEventPublisher eventPublisher;

    public IngredientServiceImpl(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /**
     * {@inheritDoc}
     * <p>
     * 使用 {@link LambdaQueryWrapper} 动态拼装查询条件：
     * <ul>
     * <li>keyword 不为空 → LIKE '%keyword%'（名称模糊匹配）</li>
     * <li>category 不为空 → category = #{category}（精确匹配）</li>
     * </ul>
     * 由 MyBatis-Plus 分页插件自动注入 LIMIT/OFFSET，无需手动拼 SQL。
     */
    @Override
    public IPage<IngredientBase> pageIngredients(int pageNo, int pageSize, String keyword, String category) {
        LambdaQueryWrapper<IngredientBase> wrapper = new LambdaQueryWrapper<>();

        // 关键字模糊搜索（条件为空时自动跳过，不影响 SQL）
        wrapper.like(StringUtils.isNotBlank(keyword), IngredientBase::getName, keyword);

        // 分类精确过滤
        wrapper.eq(StringUtils.isNotBlank(category), IngredientBase::getCategory, category);

        // 默认按 id 倒序（最新录入的排前面）
        wrapper.orderByDesc(IngredientBase::getId);

        log.info("[食材分页] pageNo={}, pageSize={}, keyword={}, category={}", pageNo, pageSize, keyword, category);
        return this.page(new Page<>(pageNo, pageSize), wrapper);
    }

    /**
     * {@inheritDoc}
     * <p>
     * 委托 Mapper 层 XML 中的 {@code selectPageByQuery} 动态 SQL，
     * 支持热量/GI值/蛋白质范围过滤以及基于 {@code JSON_CONTAINS} 的过敏原标签匹配。
     * 所有查询字段均为可选，null 值在 XML 中通过 {@code <if>} 自动跳过。
     *
     * @param query 多维度查询条件（含分页参数 pageNo / pageSize）
     */
    @Override
    public IPage<IngredientBase> pageIngredientsByQuery(IngredientQueryDTO query) {
        log.info("[食材精确多维查询] keyword={}, category={}, minKcal={}, maxKcal={}, maxProtein={}, minFat={}, maxSodium={}",
                query.getKeyword(), query.getCategory(),
                query.getMinKcal(), query.getMaxKcal(),
                query.getMaxProtein(), query.getMinFat(),
                query.getMaxSodium());
        return baseMapper.selectPageByQuery(
                new Page<>(query.getPageNo(), query.getPageSize()),
                query);
    }

    /**
     * {@inheritDoc}
     * <p>
     * 委托 Mapper 层的 {@code selectPageByDictQuery} 动态 SQL 做 C 端健康等级枚举层面的过滤。
     */
    @Override
    public IPage<IngredientBase> pageIngredientsByDictQuery(
            com.chenxu.recipejavabackend.dto.IngredientDictQueryDTO query) {
        log.info("[食材字典多维查询] keyword={}, pLevel={}, fLevel={}, sLevel={}, gLevel={}",
                query.getKeyword(), query.getProteinLevel(), query.getFatLevel(),
                query.getSodiumLevel(), query.getGiLevel());
        return baseMapper.selectPageByDictQuery(
                new Page<>(query.getPageNo(), query.getPageSize()),
                query);
    }

    /**
     * {@inheritDoc}
     * <p>
     * 调用 Mapper 层的 {@code selectByKeyword} 方法，返回最多 20 条匹配记录。
     * 该接口专为前端食材远程搜索下拉框设计，无需分页。
     */
    @Override
    public List<IngredientBase> searchByKeyword(String keyword) {
        if (StringUtils.isBlank(keyword)) {
            throw new BusinessException(400, "搜索关键字不能为空");
        }
        log.info("[食材搜索] keyword={}", keyword);
        return baseMapper.selectByKeyword(keyword);
    }

    /**
     * {@inheritDoc}
     * <p>
     * 使用 {@link LambdaQueryWrapper} 的 {@code select().groupBy()} 仅查询 category 字段，
     * 避免全表数据传输，性能最优。
     */
    @Override
    @Cacheable(value = "ingredientCategories", key = "'all'")
    public List<String> listCategories() {
        // 仅 SELECT category 字段，GROUP BY 去重，按字母升序
        LambdaQueryWrapper<IngredientBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(IngredientBase::getCategory)
                .groupBy(IngredientBase::getCategory)
                .orderByAsc(IngredientBase::getCategory);

        return this.list(wrapper)
                .stream()
                .map(IngredientBase::getCategory)
                .collect(Collectors.toList());
    }

    /**
     * {@inheritDoc}
     * <p>
     * 使用 JSON_CONTAINS 等匹配逻辑查找含有相同或相似 tags 的平替食材。
     */
    @Override
    public List<IngredientBase> getSubstituteIngredients(Long id) {
        IngredientBase currentIngredient = getById(id);
        if (currentIngredient == null) {
            throw new BusinessException(400, "原食材不存在");
        }

        List<String> tags = currentIngredient.getSubstituteTags();
        if (tags == null || tags.isEmpty()) {
            // 没有配置平替标签，直接返回空列表
            return List.of();
        }

        LambdaQueryWrapper<IngredientBase> wrapper = new LambdaQueryWrapper<>();

        // 排除当前自身
        wrapper.ne(IngredientBase::getId, id);

        // 使用 JSON_CONTAINS 查找含有任一 tag 的食材
        // 为了安全拼接 JSON_CONTAINS，通过 apply 注入
        List<String> orConditions = tags.stream()
                .map(tag -> "JSON_CONTAINS(substitute_tags, '\"" + tag + "\"')")
                .collect(Collectors.toList());

        String jsonMatchSql = String.join(" OR ", orConditions);
        wrapper.apply("(" + jsonMatchSql + ")");

        // 返回前10个即可
        wrapper.last("LIMIT 10");

        return this.list(wrapper);
    }

    /**
     * {@inheritDoc}
     * <p>
     * 新增流程：
     * <ol>
     * <li>调用 {@code baseMapper.countByName(name, null)} 全局校验名称唯一性</li>
     * <li>将 DTO 字段逐一拷贝到实体（手动映射，避免引入 ModelMapper/BeanUtils 等额外依赖）</li>
     * <li>调用 {@code save(entity)} 持久化</li>
     * </ol>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "ingredientCategories", allEntries = true)
    public void addIngredient(IngredientAddDTO dto) {
        // 1. 名称唯一性校验（excludeId=null 代表不排除任何ID，即全局唯一性检查）
        int count = baseMapper.countByName(dto.getName(), null);
        if (count > 0) {
            throw new BusinessException(400, "食材名称「" + dto.getName() + "」已存在，请勿重复添加");
        }

        // 2. DTO → Entity 映射
        IngredientBase entity = buildEntityFromAddDTO(dto);

        // 3. 持久化（id 由雪花算法自动生成，createTime/updateTime 由 AutoFillHandler 填充）
        save(entity);
        log.info("[食材新增] 成功，ID: {}, 名称: {}", entity.getId(), entity.getName());
    }

    /**
     * {@inheritDoc}
     * <p>
     * 修改流程：
     * <ol>
     * <li>校验食材是否存在</li>
     * <li>调用 {@code baseMapper.countByName(name, dto.getId())} 排除自身后校验名称唯一性</li>
     * <li>将 DTO 字段更新到实体，调用 {@code updateById(entity)} 持久化</li>
     * </ol>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "ingredientCategories", allEntries = true)
    public void updateIngredient(IngredientUpdateDTO dto) {
        // 1. 校验食材是否存在
        IngredientBase existing = getById(dto.getId());
        if (existing == null) {
            throw new BusinessException(400, "食材不存在，ID: " + dto.getId());
        }

        // 2. 名称唯一性校验（排除自身ID，允许名称不变的更新操作）
        int count = baseMapper.countByName(dto.getName(), dto.getId());
        if (count > 0) {
            throw new BusinessException(400, "食材名称「" + dto.getName() + "」已被其他食材使用");
        }

        // 3. 检查核心营养字段是否发生变更 (引起食谱重算的条件)
        boolean nutritionChanged = isNutritionChanged(existing, dto);

        // 4. DTO → Entity 映射（只覆盖本次传入的字段）
        IngredientBase entity = buildEntityFromUpdateDTO(dto);

        // 5. 按 ID 更新（MyBatis-Plus 默认仅更新非 null 字段）
        updateById(entity);
        log.info("[食材修改] 成功，ID: {}, 名称: {}", entity.getId(), entity.getName());

        // 6. 如果营养发生了变更，发布 Spring Event 异步触发涉及该食材的食谱重算
        if (nutritionChanged) {
            log.info("[食材修改] 营养值发生变更，发布 IngredientNutritionChangedEvent, ID: {}", entity.getId());
            eventPublisher.publishEvent(new IngredientNutritionChangedEvent(this, entity.getId()));
        }
    }

    /**
     * {@inheritDoc}
     * <p>
     * 删除前先校验食材是否存在，避免返回误导性的成功响应。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "ingredientCategories", allEntries = true)
    public void deleteIngredient(Long id) {
        // 1. 校验食材是否存在
        IngredientBase existing = getById(id);
        if (existing == null) {
            throw new BusinessException(400, "食材不存在或已被删除，ID: " + id);
        }

        // 2. 执行删除
        removeById(id);
        log.info("[食材删除] 成功，ID: {}, 名称: {}", id, existing.getName());
    }

    // =================== 私有工具方法 ===================

    /**
     * 将 {@link IngredientAddDTO} 转换为 {@link IngredientBase} 实体。
     * 私有方法，仅供本类使用，避免 Controller/Service 接口层暴露 Entity。
     *
     * @param dto 新增请求体
     * @return 可直接 save 的实体对象
     */
    private IngredientBase buildEntityFromAddDTO(IngredientAddDTO dto) {
        IngredientBase entity = new IngredientBase();
        entity.setName(dto.getName());
        entity.setCategory(dto.getCategory());
        entity.setEnergyKcal(dto.getEnergyKcal());
        entity.setProteinG(dto.getProteinG());
        entity.setFatG(dto.getFatG());
        entity.setCarbsG(dto.getCarbsG());
        entity.setSodiumMg(dto.getSodiumMg());
        entity.setPurineMg(dto.getPurineMg());
        entity.setGiValue(dto.getGiValue());
        entity.setAllergenTags(dto.getAllergenTags());
        entity.setReligiousTags(dto.getReligiousTags());
        entity.setSubstituteTags(dto.getSubstituteTags());
        return entity;
    }

    /**
     * 将 {@link IngredientUpdateDTO} 转换为 {@link IngredientBase} 实体。
     * 与新增的区别：包含 {@code id} 字段，供 {@code updateById} 使用。
     *
     * @param dto 修改请求体
     * @return 可直接 updateById 的实体对象
     */
    private IngredientBase buildEntityFromUpdateDTO(IngredientUpdateDTO dto) {
        IngredientBase entity = new IngredientBase();
        entity.setId(dto.getId());
        entity.setName(dto.getName());
        entity.setCategory(dto.getCategory());
        entity.setEnergyKcal(dto.getEnergyKcal());
        entity.setProteinG(dto.getProteinG());
        entity.setFatG(dto.getFatG());
        entity.setCarbsG(dto.getCarbsG());
        entity.setSodiumMg(dto.getSodiumMg());
        entity.setPurineMg(dto.getPurineMg());
        entity.setGiValue(dto.getGiValue());
        entity.setAllergenTags(dto.getAllergenTags());
        entity.setReligiousTags(dto.getReligiousTags());
        entity.setSubstituteTags(dto.getSubstituteTags());
        return entity;
    }

    /**
     * 判断核心营养字段是否发生了变更
     */
    private boolean isNutritionChanged(IngredientBase existing, IngredientUpdateDTO dto) {
        if (dto.getEnergyKcal() != null && existing.getEnergyKcal() != null
                && dto.getEnergyKcal().compareTo(existing.getEnergyKcal()) != 0)
            return true;
        if (dto.getSodiumMg() != null && existing.getSodiumMg() != null
                && dto.getSodiumMg().compareTo(existing.getSodiumMg()) != 0)
            return true;
        if (dto.getGiValue() != null && existing.getGiValue() != null
                && dto.getGiValue().compareTo(existing.getGiValue()) != 0)
            return true;
        return false;
    }
}
