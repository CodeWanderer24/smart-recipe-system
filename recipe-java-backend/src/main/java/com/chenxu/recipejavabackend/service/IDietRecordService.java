package com.chenxu.recipejavabackend.service;

import com.chenxu.recipejavabackend.dto.CheckinDTO;
import com.chenxu.recipejavabackend.entity.DietRecord;

import java.math.BigDecimal;
import java.util.List;

public interface IDietRecordService {

    /**
     * 健康打卡
     * 事务操作：保存打卡记录 + 更新积分 + 更新餐单状态
     *
     * @param dto 打卡请求
     */
    void checkin(CheckinDTO dto);

    /**
     * 获取用户指定日期的打卡记录
     *
     * @param userId   用户ID
     * @param mealDate 用餐日期
     * @return 打卡记录列表
     */
    List<com.chenxu.recipejavabackend.vo.DietRecordVO> getRecordsByDate(Long userId, java.time.LocalDate mealDate);

    /**
     * 计算实际摄入热量
     *
     * @param totalKcal     食谱总热量
     * @param intakePortion 摄入份量
     * @return 实际摄入热量
     */
    int calculateRealKcal(Integer totalKcal, BigDecimal intakePortion);

}