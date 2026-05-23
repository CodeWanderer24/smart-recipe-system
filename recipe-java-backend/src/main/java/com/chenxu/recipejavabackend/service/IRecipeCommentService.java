package com.chenxu.recipejavabackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.chenxu.recipejavabackend.dto.CommentSubmitDTO;
import com.chenxu.recipejavabackend.dto.ReviewQueryDTO;
import com.chenxu.recipejavabackend.entity.RecipeComment;
import com.chenxu.recipejavabackend.vo.RecipeCommentVO;

import java.util.List;

public interface IRecipeCommentService extends IService<RecipeComment> {

    /**
     * 提交评价（含重复评价校验和积分奖励）
     */
    void submitComment(CommentSubmitDTO dto);

    /**
     * 获取指定食谱已审核通过的评价列表（含用户昵称回显）
     */
    List<RecipeCommentVO> getApprovedComments(Long recipeId);

    /**
     * 【管理端】分页查询评价审核列表
     */
    IPage<RecipeCommentVO> pageReviewAudit(ReviewQueryDTO query);

    /**
     * 【管理端】更新评价的审核状态
     */
    void updateAuditStatus(Long id, Integer status);
}