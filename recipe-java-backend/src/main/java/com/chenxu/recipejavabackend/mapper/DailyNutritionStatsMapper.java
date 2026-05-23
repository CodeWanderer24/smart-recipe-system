package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.DailyNutritionStats;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 每日营养摄入统计表 Mapper 接口（报表加速层）
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增统计：insert(DailyNutritionStats entity)
 * ✅ 按ID删除：deleteById(Long id)
 * ✅ 按ID修改：updateById(DailyNutritionStats entity) ← 每次打卡后更新累计值
 * ✅ 按ID查询：selectById(Long id)
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface DailyNutritionStatsMapper extends BaseMapper<DailyNutritionStats> {

    // =================== 查询 ===================

    /**
     * 查询某用户某天的统计（首页"今日圆环图"专用查询）
     *
     * @param userId   用户ID
     * @param statDate 统计日期
     * @return 当天统计，不存在则返回 null
     */
    @Select("SELECT * FROM daily_nutrition_stats WHERE user_id = #{userId} AND stat_date = #{statDate} LIMIT 1")
    DailyNutritionStats selectByUserAndDate(
            @Param("userId") Long userId,
            @Param("statDate") LocalDate statDate);

    /**
     * 查询某用户日期范围内的统计列表（"本周折线图"专用）
     *
     * @param userId    用户ID
     * @param startDate 开始日期（含）
     * @param endDate   结束日期（含）
     * @return 按日期升序的统计列表（折线图X轴的数据顺序）
     */
    @Select("SELECT * FROM daily_nutrition_stats WHERE user_id = #{userId} AND stat_date BETWEEN #{startDate} AND #{endDate} ORDER BY stat_date ASC")
    List<DailyNutritionStats> selectByUserAndDateRange(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    // =================== 修改 ===================

    /**
     * 用户每次打卡后，原子累加当日热量及各宏量营养素
     * 使用 += 原子运算，而不是先 SELECT 再 UPDATE，在高并发下更安全
     *
     * @param userId     用户ID
     * @param statDate   统计日期
     * @param addKcal    本次打卡新增热量
     * @param addProtein 本次新增蛋白质（g）
     * @param addFat     本次新增脂肪（g）
     * @param addCarbs   本次新增碳水（g）
     * @return 影响的行数（0=当天记录不存在，需先 insert）
     */
    @Update("UPDATE daily_nutrition_stats SET " +
            "total_intake_kcal = total_intake_kcal + #{addKcal}, " +
            "protein_intake = protein_intake + #{addProtein}, " +
            "fat_intake = fat_intake + #{addFat}, " +
            "carbs_intake = carbs_intake + #{addCarbs} " +
            "WHERE user_id = #{userId} AND stat_date = #{statDate}")
    int addNutritionByUserAndDate(
            @Param("userId") Long userId,
            @Param("statDate") LocalDate statDate,
            @Param("addKcal") Integer addKcal,
            @Param("addProtein") BigDecimal addProtein,
            @Param("addFat") BigDecimal addFat,
            @Param("addCarbs") BigDecimal addCarbs);

    // =================== 删除 ===================

    /**
     * 删除某用户某天的统计（用户撤回打卡后需重新统计时，先删再重建）
     *
     * @param userId   用户ID
     * @param statDate 统计日期
     * @return 删除的行数
     */
    @Delete("DELETE FROM daily_nutrition_stats WHERE user_id = #{userId} AND stat_date = #{statDate}")
    int deleteByUserAndDate(@Param("userId") Long userId, @Param("statDate") LocalDate statDate);
}
