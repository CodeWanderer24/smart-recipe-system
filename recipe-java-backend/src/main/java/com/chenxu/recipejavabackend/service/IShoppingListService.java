package com.chenxu.recipejavabackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.chenxu.recipejavabackend.dto.ShoppingItemDTO;
import com.chenxu.recipejavabackend.entity.ShoppingList;

import java.time.LocalDate;
import java.util.List;

/**
 * 购物清单服务接口
 *
 * @author chenxu
 */
public interface IShoppingListService extends IService<ShoppingList> {

    /**
     * 获取家庭最新的（未完成的）一份购物清单。
     * 临时 MVP 逻辑：若数据库无清单，则主动模拟推演生成一份测试清单并保存。
     *
     * @param familyId 当前登录用户的家庭ID
     * @return 实体级清单
     */
    ShoppingList getLatestShoppingList(Long familyId);

    /**
     * 更新清单食材勾选状态 (局部更新 JSON)
     *
     * @param listId    购物清单 ID
     * @param itemIndex 待更新食材的在 items_json 列表中的下标索引
     * @param newStatus 0:未购买, 1:已购买
     */
    void toggleItemStatus(Long listId, int itemIndex, int newStatus);

    /**
     * 根据餐单计划异步生成购物清单
     * 核心聚合算法：拆解食谱食材 -> 用量换算 -> 同类合并 -> 分类整理
     *
     * @param familyId       家庭ID
     * @param recipeIds      食谱ID列表
     * @param familySize     家庭用餐人数
     * @param standardServings 标准份量基准（默认为2人份）
     * @param planDate       计划用餐日期
     */
    void generateShoppingListAsync(Long familyId, List<Long> recipeIds, int familySize, int standardServings, LocalDate planDate);

    /**
     * 根据餐单计划同步生成购物清单（带事务）
     *
     * @param familyId       家庭ID
     * @param recipeIds      食谱ID列表
     * @param familySize     家庭用餐人数
     * @param standardServings 标准份量基准（默认为2人份）
     * @param planDate       计划用餐日期
     * @return 生成的购物清单
     */
    ShoppingList generateShoppingList(Long familyId, List<Long> recipeIds, int familySize, int standardServings, LocalDate planDate);

    /**
     * 获取今日购物清单
     *
     * @param familyId 家庭ID
     * @return 今日购物清单，若无则返回null
     */
    ShoppingList getTodayShoppingList(Long familyId);

    /**
     * 获取指定日期的购物清单
     *
     * @param familyId 家庭ID
     * @param planDate 计划日期
     * @return 购物清单
     */
    ShoppingList getShoppingListByDate(Long familyId, LocalDate planDate);

    /**
     * 聚合后的购物清单项列表
     *
     * @param familyId 家庭ID
     * @return 按分类和超市区域排序的购物清单
     */
    List<ShoppingItemDTO> getAggregatedItems(Long familyId);

    /**
     * 获取家庭成员数量
     *
     * @param familyId 家庭ID
     * @return 家庭成员数量，默认为1
     */
    int getFamilySize(Long familyId);
}
