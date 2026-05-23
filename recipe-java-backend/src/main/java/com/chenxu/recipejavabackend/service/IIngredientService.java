package com.chenxu.recipejavabackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.chenxu.recipejavabackend.dto.IngredientAddDTO;
import com.chenxu.recipejavabackend.dto.IngredientQueryDTO;
import com.chenxu.recipejavabackend.dto.IngredientUpdateDTO;
import com.chenxu.recipejavabackend.entity.IngredientBase;

import java.util.List;

/**
 * 食材管理业务层接口
 * <p>
 * 继承 {@link IService} 获得 MyBatis-Plus 完整 CRUD 能力，
 * 并在此基础上扩展分页查询、关键字搜索、分类列表等食材特有的业务方法。
 *
 * @author chenxu
 */
public interface IIngredientService extends IService<IngredientBase> {

    /**
     * 分页查询食材列表（旧版：仅支持关键字模糊搜索 + 分类精确过滤）
     *
     * @param pageNo   当前页码（从 1 开始）
     * @param pageSize 每页条数
     * @param keyword  食材名称关键字（为空则不过滤）
     * @param category 食材分类（为空则不过滤）
     * @return MyBatis-Plus 分页结果，包含 records、total、pages 等字段
     */
    IPage<IngredientBase> pageIngredients(int pageNo, int pageSize, String keyword, String category);

    /**
     * 多维度富查询分页（增强版）
     * <p>
     * 在旧版基础上新增：热量范围（minKcal/maxKcal）、GI值上限（maxGiValue）、
     * 蛋白质下限（minProtein）、过敏原标签包含查询（allergenTag - 基于 JSON_CONTAINS）。
     * 所有条件均为可选，不传则忽略。
     *
     * @param query 多维度查询条件 DTO（含分页参数）
     * @return MyBatis-Plus 分页结果
     */
    IPage<IngredientBase> pageIngredientsByQuery(IngredientQueryDTO query);

    /**
     * 多维度字典富查询分页（面向 C 端）
     * <p>
     * 使用强类型的枚举字典过滤食材范围。
     *
     * @param query 字典查询条件 DTO
     * @return 分页结果
     */
    IPage<IngredientBase> pageIngredientsByDictQuery(com.chenxu.recipejavabackend.dto.IngredientDictQueryDTO query);

    /**
     * 关键字远程搜索（供前端录入食谱时的食材选择下拉框使用）
     * <p>
     * 返回最多 20 条模糊匹配结果，按名称升序排列，响应速度优先。
     *
     * @param keyword 搜索关键字（不能为空）
     * @return 匹配的食材列表（最多 20 条）
     */
    List<IngredientBase> searchByKeyword(String keyword);

    /**
     * 获取所有不重复的食材分类列表（供分类筛选下拉框使用）
     * <p>
     * 直接从数据库 GROUP BY 查询，数据始终与实际食材保持同步。
     *
     * @return 不重复的分类名称列表，如：["肉类", "蔬菜", "海鲜"]
     */
    List<String> listCategories();

    /**
     * 获取指定食材的推荐平替食材列表
     * <p>
     * 基于被查食材的 `substitute_tags` 进行关联查询。
     *
     * @param id 原食材 ID
     * @return 推荐的平替食材列表（最多返回相似度最靠前的结果）
     */
    List<IngredientBase> getSubstituteIngredients(Long id);

    /**
     * 新增食材
     * <p>
     * 执行名称唯一性校验（全局，不排除任何ID），通过后创建食材记录。
     *
     * @param dto 新增请求体（含 @Valid 预校验）
     * @throws com.chenxu.recipejavabackend.exception.BusinessException 名称已存在时抛出（code:
     *                                                                  400）
     */
    void addIngredient(IngredientAddDTO dto);

    /**
     * 修改食材信息
     * <p>
     * 执行名称唯一性校验（排除自身 ID，允许名称不变的更新），通过后更新食材记录。
     *
     * @param dto 修改请求体（含 {@code id} 字段）
     * @throws com.chenxu.recipejavabackend.exception.BusinessException 名称被他人占用 或
     *                                                                  食材不存在时抛出
     */
    void updateIngredient(IngredientUpdateDTO dto);

    /**
     * 删除食材
     * <p>
     * 先校验食材是否存在，存在则删除，不存在则抛出业务异常。
     *
     * @param id 食材 ID
     * @throws com.chenxu.recipejavabackend.exception.BusinessException 食材不存在时抛出（code:
     *                                                                  400）
     */
    void deleteIngredient(Long id);
}
