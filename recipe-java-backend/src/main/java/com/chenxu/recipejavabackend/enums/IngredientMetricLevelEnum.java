package com.chenxu.recipejavabackend.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 食材各项生理指标范围判定标准枚举（高/中/低）
 *
 * <p>
 * 提供给前端渲染选项库，也用于后端接收入参时映射为具体的动态 SQL 范围。
 * 范围划分参考中国居民膳食指南等常见营养学基础：
 * <ul>
 * <li>蛋白质 (g/100g): <10为低，10~20为中，>20为高 (肉、蛋、豆制品主要参考)</li>
 * <li>脂肪 (g/100g): <3为低，3~15为中，>15为高 (符合《预包装食品营养标签通则》低脂标准)</li>
 * <li>钠 (mg/100g): <120为低，120~600为中，>600为高 (高于600mg属高钠食品)</li>
 * <li>GI 值: <55为低，55~70为中，>70为高 (国际标准)</li>
 * </ul>
 * </p>
 */
@Getter
@AllArgsConstructor
public enum IngredientMetricLevelEnum {

    // ==== 蛋白质 ====
    PROTEIN_LOW("PROTEIN_LOW", "低蛋白 (<10g)", 0.0, 10.0),
    PROTEIN_MEDIUM("PROTEIN_MEDIUM", "中蛋白 (10g~20g)", 10.0, 20.0),
    PROTEIN_HIGH("PROTEIN_HIGH", "高蛋白 (>=20g)", 20.0, 9999.0),

    // ==== 脂肪 ====
    FAT_LOW("FAT_LOW", "低脂 (<3g)", 0.0, 3.0),
    FAT_MEDIUM("FAT_MEDIUM", "中脂 (3g~15g)", 3.0, 15.0),
    FAT_HIGH("FAT_HIGH", "高脂 (>=15g)", 15.0, 9999.0),

    // ==== 钠含量 ====
    SODIUM_LOW("SODIUM_LOW", "低钠 (<120mg)", 0.0, 120.0),
    SODIUM_MEDIUM("SODIUM_MEDIUM", "中钠 (120mg~600mg)", 120.0, 600.0),
    SODIUM_HIGH("SODIUM_HIGH", "高钠 (>=600mg)", 600.0, 99999.0),

    // ==== GI 值 ====
    GI_LOW("GI_LOW", "低GI (<55)", 0.0, 55.0),
    GI_MEDIUM("GI_MEDIUM", "中GI (55~70)", 55.0, 70.0),
    GI_HIGH("GI_HIGH", "高GI (>=70)", 70.0, 100.0);

    private final String code;
    private final String desc;
    private final Double min;
    private final Double max;
}
