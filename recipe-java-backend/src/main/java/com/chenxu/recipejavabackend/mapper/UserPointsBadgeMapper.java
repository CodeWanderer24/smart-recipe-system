package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.UserPointsBadge;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 积分与健康徽章表 Mapper 接口
 *
 * @author chenxu
 */
@Mapper
public interface UserPointsBadgeMapper extends BaseMapper<UserPointsBadge> {

    /**
     * 根据用户ID查询积分与徽章记录（该表每个用户只有一条记录）
     *
     * @param userId 用户ID
     * @return 积分与徽章实体
     */
    @Select("SELECT * FROM user_points_badge WHERE user_id = #{userId} LIMIT 1")
    UserPointsBadge selectByUserId(@Param("userId") Long userId);

    /**
     * 增加用户积分（使用数据库原子 UPDATE 避免并发下的积分计算错误）
     * 例如：用户打卡 +10分，直接让数据库执行 SET points_balance = points_balance + 10
     *
     * @param userId 用户ID
     * @param points 要增加的积分数（传负数则为扣分）
     * @return 更新行数
     */
    @Update("UPDATE user_points_badge SET points_balance = points_balance + #{points} WHERE user_id = #{userId}")
    int addPoints(@Param("userId") Long userId, @Param("points") int points);
}
