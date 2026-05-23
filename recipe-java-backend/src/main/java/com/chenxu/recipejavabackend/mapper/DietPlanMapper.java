package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.DietPlan;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 长期饮食规划表 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增规划：insert(DietPlan entity) ← 保存餐单后写入
 * ✅ 按ID删除：deleteById(Long id)
 * ✅ 按ID修改：updateById(DietPlan entity)
 * ✅ 按ID查询：selectById(Long id)
 * 注意：批量生成一周规划，在 Service 层调用 saveBatch()
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface DietPlanMapper extends BaseMapper<DietPlan> {

        // =================== 查询 ===================

        /**
         * 查询某家庭指定日期的全部餐次规划（一天最多3条：早中晚）
         *
         * @param familyId 家庭ID
         * @param planDate 规划日期
         * @return 当天所有餐次规划列表，按餐别升序
         */
        @Select("SELECT * FROM diet_plan WHERE family_id = #{familyId} AND plan_date = #{planDate} ORDER BY meal_type ASC")
        List<DietPlan> selectByFamilyAndDate(
                        @Param("familyId") Long familyId,
                        @Param("planDate") LocalDate planDate);

        /**
         * 查询某家庭日期范围内的所有规划（周/月视图）
         *
         * @param familyId  家庭ID
         * @param startDate 开始日期（含）
         * @param endDate   结束日期（含）
         * @return 按日期+餐别升序的规划列表
         */
        @Select("SELECT * FROM diet_plan WHERE family_id = #{familyId} AND plan_date BETWEEN #{startDate} AND #{endDate} ORDER BY plan_date ASC, meal_type ASC")
        List<DietPlan> selectByFamilyAndDateRange(
                        @Param("familyId") Long familyId,
                        @Param("startDate") LocalDate startDate,
                        @Param("endDate") LocalDate endDate);

        // =================== 修改 ===================

        /**
         * 将某餐计划状态标记为"已完成打卡"（用户打卡后调用）
         *
         * @param id 规划ID
         * @return 影响的行数
         */
        @Update("UPDATE diet_plan SET status = 1 WHERE id = #{id}")
        int markAsCheckedIn(@Param("id") Long id);

        /**
         * 取消某餐计划（用户主动取消或换菜时调用）
         *
         * @param id 规划ID
         * @return 影响的行数
         */
        @Update("UPDATE diet_plan SET status = 2 WHERE id = #{id}")
        int markAsCancelled(@Param("id") Long id);

        // =================== 删除 ===================

        /**
         * 删除某家庭指定日期的所有规划（重新生成当天餐单前先清理旧的）
         *
         * @param familyId 家庭ID
         * @param planDate 日期
         * @return 删除的行数
         */
        @Delete("DELETE FROM diet_plan WHERE family_id = #{familyId} AND plan_date = #{planDate}")
        int deleteByFamilyAndDate(@Param("familyId") Long familyId, @Param("planDate") LocalDate planDate);
}
