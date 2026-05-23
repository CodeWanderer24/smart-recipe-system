package com.chenxu.recipejavabackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chenxu.recipejavabackend.entity.RecipeIngredientRel;
import com.chenxu.recipejavabackend.mapper.RecipeIngredientRelMapper;
import com.chenxu.recipejavabackend.service.IRecipeIngredientRelService;
import org.springframework.stereotype.Service;

/**
 * 食谱-食材关联表业务层实现类
 * <p>
 * 继承 {@link ServiceImpl} 获得完整 CRUD，
 * 核心用途是为 {@link RecipeServiceImpl} 提供 {@code saveBatch()} 批量写入能力。
 *
 * @author chenxu
 */
@Service
public class RecipeIngredientRelServiceImpl
        extends ServiceImpl<RecipeIngredientRelMapper, RecipeIngredientRel>
        implements IRecipeIngredientRelService {
    // 无额外业务方法，完全使用 ServiceImpl 提供的 saveBatch / remove 等
}
