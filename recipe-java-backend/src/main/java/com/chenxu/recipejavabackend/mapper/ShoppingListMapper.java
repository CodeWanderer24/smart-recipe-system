package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.ShoppingList;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 购物清单任务表 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增清单：insert(ShoppingList entity)
 * ✅ 按ID删除：deleteById(Long id)
 * ✅ 按ID修改：updateById(ShoppingList entity) ← 保存最新的 items_json
 * ✅ 按ID查询：selectById(Long id)
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface ShoppingListMapper extends BaseMapper<ShoppingList> {

    // =================== 查询 ===================

    /**
     * 查询某家庭指定日期的购物清单
     *
     * @param familyId 家庭ID
     * @param planDate 计划日期
     * @return 购物清单，无则返回 null
     */
    @Select("SELECT * FROM shopping_list WHERE family_id = #{familyId} AND plan_date = #{planDate} LIMIT 1")
    ShoppingList selectByFamilyAndDate(
            @Param("familyId") Long familyId,
            @Param("planDate") LocalDate planDate);

    /**
     * 查询某家庭的历史购物清单列表（"历史记录"页面）
     *
     * @param familyId 家庭ID
     * @return 按日期倒序的清单列表
     */
    @Select("SELECT * FROM shopping_list WHERE family_id = #{familyId} ORDER BY plan_date DESC")
    List<ShoppingList> selectHistoryByFamilyId(@Param("familyId") Long familyId);

    // =================== 修改 ===================

    /**
     * 将清单整体状态改为"已完成"（全部食材购买完毕后调用）
     *
     * @param id 清单ID
     * @return 影响的行数
     */
    @Update("UPDATE shopping_list SET status = 1, update_time = NOW() WHERE id = #{id}")
    int markAsCompleted(@Param("id") Long id);

    /**
     * 更新清单的 items_json 内容（用户勾选某个食材为"已买"，同步持久化到数据库）
     * 注意：比 updateById 更高效，只更新一个字段
     *
     * @param id        清单ID
     * @param itemsJson 最新的 JSON 字符串（由 Jackson 序列化后传入）
     * @return 影响的行数
     */
    @Update("UPDATE shopping_list SET items_json = #{itemsJson}, update_time = NOW() WHERE id = #{id}")
    int updateItemsJson(@Param("id") Long id, @Param("itemsJson") String itemsJson);

    // =================== 删除 ===================

    /**
     * 删除某家庭指定日期的购物清单（重新生成清单前先删旧的）
     *
     * @param familyId 家庭ID
     * @param planDate 计划日期
     * @return 删除的行数
     */
    @Delete("DELETE FROM shopping_list WHERE family_id = #{familyId} AND plan_date = #{planDate}")
    int deleteByFamilyAndDate(@Param("familyId") Long familyId, @Param("planDate") LocalDate planDate);
}
