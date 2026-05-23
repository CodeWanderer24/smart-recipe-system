package com.chenxu.recipejavabackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxu.recipejavabackend.entity.RecipeComment;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * UGC评分与评价表 Mapper 接口
 *
 * ============================================================
 * 【继承自 BaseMapper 的内置 CRUD】
 * ✅ 新增评价：insert(RecipeComment entity)
 * ✅ 按ID删除：deleteById(Long id) ← 管理员驳回后删除
 * ✅ 按ID修改：updateById(RecipeComment entity)
 * ✅ 按ID查询：selectById(Long id)
 * ✅ 条件分页：selectPage(Page, Wrapper) ← 管理后台列表
 * ============================================================
 *
 * @author chenxu
 */
@Mapper
public interface RecipeCommentMapper extends BaseMapper<RecipeComment> {

    // =================== 查询 ===================

    /**
     * 查询某食谱下所有【审核通过(audit_status=1)】的评价（C端展示专用，风控核心）
     *
     * @param recipeId 食谱ID
     * @return 已通过的评价，按时间倒序
     */
    @Select("SELECT * FROM recipe_comment WHERE recipe_id = #{recipeId} AND audit_status = 1 ORDER BY create_time DESC")
    List<RecipeComment> selectApprovedByRecipeId(@Param("recipeId") Long recipeId);

    /**
     * 查询所有【待审核(audit_status=0)】的评价（管理后台审核队列）
     *
     * @return 待审核列表，先提交先审核（升序）
     */
    @Select("SELECT * FROM recipe_comment WHERE audit_status = 0 ORDER BY create_time ASC")
    List<RecipeComment> selectPendingAuditList();

    /**
     * 计算某食谱的平均评分（更新热度值、推荐排序使用）
     *
     * @param recipeId 食谱ID
     * @return 平均评分（1.0~5.0），无数据则返回 null
     */
    @Select("SELECT AVG(rating) FROM recipe_comment WHERE recipe_id = #{recipeId} AND audit_status = 1")
    Double selectAvgRatingByRecipeId(@Param("recipeId") Long recipeId);

    /**
     * 检查某用户是否已对某食谱评过价（每人每道菜只能评一次）
     *
     * @param recipeId 食谱ID
     * @param userId   用户ID
     * @return 存在的记录数（0=未评，>0=已评）
     */
    @Select("SELECT COUNT(*) FROM recipe_comment WHERE recipe_id = #{recipeId} AND user_id = #{userId}")
    int countByRecipeAndUser(@Param("recipeId") Long recipeId, @Param("userId") Long userId);

    // =================== 修改（审核操作）===================

    /**
     * 修改评价的审核状态（管理员审核操作：通过/驳回）
     *
     * @param id          评价ID
     * @param auditStatus 新审核状态（1:通过，2:驳回）
     * @return 影响的行数
     */
    @Update("UPDATE recipe_comment SET audit_status = #{auditStatus} WHERE id = #{id}")
    int updateAuditStatus(@Param("id") Long id, @Param("auditStatus") Integer auditStatus);

    // =================== 删除 ===================

    /**
     * 删除某道食谱下的全部评价（删除食谱时级联清理）
     *
     * @param recipeId 食谱ID
     * @return 删除的行数
     */
    @Delete("DELETE FROM recipe_comment WHERE recipe_id = #{recipeId}")
    int deleteByRecipeId(@Param("recipeId") Long recipeId);
}
