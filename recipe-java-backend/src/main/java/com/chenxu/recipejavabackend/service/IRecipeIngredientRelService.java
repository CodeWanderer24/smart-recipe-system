package com.chenxu.recipejavabackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.chenxu.recipejavabackend.entity.RecipeIngredientRel;

/**
 * 食谱-食材关联表业务层接口
 * <p>
 * 继承 {@link IService} 获得完整 CRUD，核心用途是通过 {@code saveBatch()} 批量
 * 插入食材列表，避免循环单条 insert 造成的性能损耗。
 *
 * @author chenxu
 */
public interface IRecipeIngredientRelService extends IService<RecipeIngredientRel> {
    // 无额外业务方法，saveBatch / remove 等均由 IService 提供
}
