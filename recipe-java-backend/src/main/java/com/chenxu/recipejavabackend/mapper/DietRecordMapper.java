package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.DietRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 饮食打卡记录表 Mapper 接口
 *
 * @author chenxu
 */
@Mapper
public interface DietRecordMapper extends BaseMapper<DietRecord> {

    /**
     * 查询某用户某天的所有打卡记录（用于计算当日营养摄入总量）
     *
     * @param userId   用户ID
     * @param mealDate 用餐日期
     * @return 当天所有打卡记录
     */
    @Select("SELECT * FROM diet_record WHERE user_id = #{userId} AND meal_date = #{mealDate} ORDER BY meal_type ASC")
    List<DietRecord> selectByUserAndDate(
            @Param("userId") Long userId,
            @Param("mealDate") LocalDate mealDate);

    /**
     * 查询某用户某日期范围内的所有打卡记录（用于生成周/月统计报表）
     *
     * @param userId    用户ID
     * @param startDate 开始日期（含）
     * @param endDate   结束日期（含）
     * @return 该时间范围内的所有打卡记录
     */
    @Select("SELECT * FROM diet_record WHERE user_id = #{userId} AND meal_date BETWEEN #{startDate} AND #{endDate} ORDER BY meal_date ASC")
    List<DietRecord> selectByUserAndDateRange(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
