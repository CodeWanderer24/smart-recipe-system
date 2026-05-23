package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxu.recipejavabackend.entity.IngredientBase;
import com.chenxu.recipejavabackend.dto.IngredientQueryDTO;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 食材营养原子库 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增食材：insert(IngredientBase entity)
 * ✅ 按ID删除：deleteById(Long id)
 * ✅ 按ID修改：updateById(IngredientBase entity) ← 修改营养数据用这个
 * ✅ 按ID查询：selectById(Long id)
 * ✅ 条件分页：selectPage(Page, Wrapper)
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface IngredientBaseMapper extends BaseMapper<IngredientBase> {

        // =================== 查询 ===================

        /**
         * 根据食材分类查询列表（管理后台筛选使用）
         *
         * @param category 食材分类，如：肉类、蔬菜
         * @return 该分类下的食材列表
         */
        @Select("SELECT * FROM ingredient_base WHERE category = #{category} ORDER BY name ASC")
        List<IngredientBase> selectByCategory(@Param("category") String category);

        /**
         * 根据名称关键字模糊搜索（食谱录入时，食材远程搜索下拉框使用）
         *
         * @param keyword 搜索关键字
         * @return 匹配的食材列表（最多20条）
         */
        @Select("SELECT * FROM ingredient_base WHERE name LIKE CONCAT('%', #{keyword}, '%') LIMIT 20")
        List<IngredientBase> selectByKeyword(@Param("keyword") String keyword);

        /**
         * 检查食材名称是否已存在（新增/修改时校验唯一性，排除自身ID）
         *
         * @param name      食材名称
         * @param excludeId 排除的ID（修改时传当前ID；新增时传 null 或 0）
         * @return 存在的记录数
         */
        @Select("<script>" +
                        "SELECT COUNT(*) FROM ingredient_base WHERE name = #{name}" +
                        "<if test='excludeId != null and excludeId != 0'> AND id != #{excludeId}</if>" +
                        "</script>")
        int countByName(@Param("name") String name, @Param("excludeId") Long excludeId);

        /**
         * 多条件动态分页查询（管理后台食材列表），动态 SQL 见 XML 文件（旧版，保留兼容）
         *
         * @param page     分页对象
         * @param keyword  关键字（可为 null）
         * @param category 分类（可为 null）
         * @return 分页结果
         */
        IPage<IngredientBase> selectPageByCondition(
                        Page<IngredientBase> page,
                        @Param("keyword") String keyword,
                        @Param("category") String category);

        /**
         * 多维度富查询分页（管理后台食材列表增强版），动态 SQL 见 XML 文件
         * <p>
         * 支持条件：名称模糊、分类精确、热量范围、GI值上限、蛋白质下限、过敏原标签（JSON_CONTAINS）。
         * 所有字段均为可选，不传则不追加对应 WHERE 子句。
         *
         * @param page  分页对象（由 Spring MVC 或 Service 层构造）
         * @param query 多维度查询条件封装（见 {@link IngredientQueryDTO}）
         * @return 分页结果（records / total / pages）
         */
        IPage<IngredientBase> selectPageByQuery(
                        Page<IngredientBase> page,
                        @Param("query") IngredientQueryDTO query);

        /**
         * 多维度字典富查询分页（面向 C 端的高级健康筛选）
         *
         * @param page  分页对象
         * @param query 字典查询条件封装（含高/中/低枚举级别）
         * @return 分页结果
         */
        IPage<IngredientBase> selectPageByDictQuery(
                        Page<IngredientBase> page,
                        @Param("query") com.chenxu.recipejavabackend.dto.IngredientDictQueryDTO query);

        // =================== 修改 ===================

        /**
         * 将某食材标记为"含过敏原"（批量更新标签后调用，更新单项布尔标记）
         * 注意：复杂 JSON 字段修改直接用 updateById(entity) 即可
         *
         * @param id           食材ID
         * @param isHighSodium 是否高钠（0/1）
         * @return 影响的行数
         */
        @Update("UPDATE ingredient_base SET sodium_mg = #{sodiumMg} WHERE id = #{id}")
        int updateSodiumById(@Param("id") Long id, @Param("sodiumMg") java.math.BigDecimal sodiumMg);
}
