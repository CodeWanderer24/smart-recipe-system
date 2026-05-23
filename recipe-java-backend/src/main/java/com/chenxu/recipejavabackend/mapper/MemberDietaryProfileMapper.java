package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.MemberDietaryProfile;
import org.apache.ibatis.annotations.*;

/**
 * 成员饮食画像与病理表 Mapper 接口
 * 注意：该表主键为 member_id（INPUT手动指定），与 family_member 强一对一绑定
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增画像：insert(MemberDietaryProfile entity) ← 保存时 member_id 需手动设置
 * ✅ 按ID删除：deleteById(Long memberId)
 * ✅ 按ID修改：updateById(MemberDietaryProfile entity) ← 修改任何画像字段用这个
 * ✅ 按ID查询：selectById(Long memberId)
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface MemberDietaryProfileMapper extends BaseMapper<MemberDietaryProfile> {

    // =================== 查询 ===================

    /**
     * 根据成员ID查询其饮食画像（一对一查询，语义更明确）
     *
     * @param memberId family_member 的 id
     * @return 饮食画像实体，不存在则返回 null
     */
    @Select("SELECT * FROM member_dietary_profile WHERE member_id = #{memberId}")
    MemberDietaryProfile selectByMemberId(@Param("memberId") Long memberId);

    /**
     * 检查某成员是否已建立饮食画像（判断是否需要 INSERT 还是 UPDATE）
     *
     * @param memberId 成员ID
     * @return 存在记录数（0=未建立，1=已建立）
     */
    @Select("SELECT COUNT(*) FROM member_dietary_profile WHERE member_id = #{memberId}")
    int countByMemberId(@Param("memberId") Long memberId);

    // =================== 修改 ===================

    /**
     * 快速更新血糖与血压体检指标（这三个值变化频率高，单独更新更高效）
     *
     * @param memberId  成员ID
     * @param latestFbg 最新空腹血糖（mmol/L）
     * @param latestSbp 最新收缩压（mmHg）
     * @param latestDbp 最新舒张压（mmHg）
     * @return 影响的行数
     */
    @Update("UPDATE member_dietary_profile SET latest_fbg = #{latestFbg}, latest_sbp = #{latestSbp}, latest_dbp = #{latestDbp}, update_time = NOW() WHERE member_id = #{memberId}")
    int updateHealthIndicators(
            @Param("memberId") Long memberId,
            @Param("latestFbg") java.math.BigDecimal latestFbg,
            @Param("latestSbp") Integer latestSbp,
            @Param("latestDbp") Integer latestDbp);

    // =================== 删除 ===================

    /**
     * 根据成员ID删除其饮食画像（删除家庭成员时同步清理画像数据）
     *
     * @param memberId 成员ID
     * @return 影响的行数
     */
    @Delete("DELETE FROM member_dietary_profile WHERE member_id = #{memberId}")
    int deleteByMemberId(@Param("memberId") Long memberId);
}
