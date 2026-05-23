package com.chenxu.recipejavabackend.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chenxu.recipejavabackend.dto.CommentSubmitDTO;
import com.chenxu.recipejavabackend.dto.ReviewQueryDTO;
import com.chenxu.recipejavabackend.entity.Recipe;
import com.chenxu.recipejavabackend.entity.RecipeComment;
import com.chenxu.recipejavabackend.entity.SysUser;
import com.chenxu.recipejavabackend.entity.UserPointsBadge;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.RecipeCommentMapper;
import com.chenxu.recipejavabackend.mapper.RecipeMapper;
import com.chenxu.recipejavabackend.mapper.SysUserMapper;
import com.chenxu.recipejavabackend.mapper.UserPointsBadgeMapper;
import com.chenxu.recipejavabackend.service.IRecipeCommentService;
import com.chenxu.recipejavabackend.vo.RecipeCommentVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecipeCommentServiceImpl extends ServiceImpl<RecipeCommentMapper, RecipeComment> implements IRecipeCommentService {

    private final SysUserMapper sysUserMapper;
    private final UserPointsBadgeMapper userPointsBadgeMapper;
    private final RecipeMapper recipeMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitComment(CommentSubmitDTO dto) {
        Long userId = StpUtil.getLoginIdAsLong();

        // 1. 检查是否重复评价
        int count = baseMapper.countByRecipeAndUser(dto.getRecipeId(), userId);
        if (count > 0) {
            throw new BusinessException("您已经评价过该食谱啦");
        }

        // 2. 保存评价记录
        RecipeComment comment = new RecipeComment();
        comment.setRecipeId(dto.getRecipeId());
        comment.setUserId(userId);
        comment.setRating(dto.getRating());
        comment.setContent(dto.getContent());
        comment.setImgUrls(dto.getImgUrls());
        comment.setAuditStatus(0); // 默认待审核

        save(comment);

        // 3. 增加积分
        UserPointsBadge pointsBadge = userPointsBadgeMapper.selectByUserId(userId);
        if (pointsBadge != null) {
            userPointsBadgeMapper.addPoints(userId, 5);
        } else {
            pointsBadge = new UserPointsBadge();
            pointsBadge.setUserId(userId);
            pointsBadge.setPointsBalance(5);
            pointsBadge.setBadgesJson(new ArrayList<>());
            userPointsBadgeMapper.insert(pointsBadge);
        }

        log.info("[UGC评价] 用户 {} 提交了食谱 {} 的评价，+5 积分", userId, dto.getRecipeId());
    }

    @Override
    public List<RecipeCommentVO> getApprovedComments(Long recipeId) {
        List<RecipeComment> comments = baseMapper.selectApprovedByRecipeId(recipeId);
        if (comments == null || comments.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> userIds = comments.stream().map(RecipeComment::getUserId).collect(Collectors.toSet());
        List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
        Map<Long, String> userMap = users.stream().collect(Collectors.toMap(SysUser::getId, SysUser::getNickname));

        return comments.stream().map(c -> {
            RecipeCommentVO vo = new RecipeCommentVO();
            BeanUtils.copyProperties(c, vo);
            vo.setUserNickname(userMap.getOrDefault(c.getUserId(), "匿名用户"));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public IPage<RecipeCommentVO> pageReviewAudit(ReviewQueryDTO query) {
        LambdaQueryWrapper<RecipeComment> wrapper = new LambdaQueryWrapper<>();

        // 状态过滤
        if (query.getAuditStatus() != null) {
            wrapper.eq(RecipeComment::getAuditStatus, query.getAuditStatus());
        }

        // 食谱名称模糊搜索
        if (StrUtil.isNotBlank(query.getRecipeName())) {
            List<Long> recipeIds = recipeMapper.selectList(new LambdaQueryWrapper<Recipe>()
                            .like(Recipe::getRecipeName, query.getRecipeName()))
                    .stream().map(Recipe::getId).collect(Collectors.toList());

            if (recipeIds.isEmpty()) {
                return new Page<>();
            }
            wrapper.in(RecipeComment::getRecipeId, recipeIds);
        }

        wrapper.orderByAsc(RecipeComment::getCreateTime);

        // 分页查询
        Page<RecipeComment> page = this.page(new Page<>(query.getPageNo(), query.getPageSize()), wrapper);

        Page<RecipeCommentVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        if (page.getRecords().isEmpty()) {
            return voPage;
        }

        Set<Long> userIds = page.getRecords().stream().map(RecipeComment::getUserId).collect(Collectors.toSet());
        Set<Long> rIds = page.getRecords().stream().map(RecipeComment::getRecipeId).collect(Collectors.toSet());

        Map<Long, String> userMap = sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, SysUser::getNickname));
        Map<Long, String> recipeMap = recipeMapper.selectBatchIds(rIds).stream()
                .collect(Collectors.toMap(Recipe::getId, Recipe::getRecipeName));

        List<RecipeCommentVO> voList = page.getRecords().stream().map(c -> {
            RecipeCommentVO vo = new RecipeCommentVO();
            BeanUtils.copyProperties(c, vo);
            vo.setUserNickname(userMap.getOrDefault(c.getUserId(), "匿名用户"));
            vo.setRecipeName(recipeMap.getOrDefault(c.getRecipeId(), "未知食谱"));
            return vo;
        }).collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public void updateAuditStatus(Long id, Integer status) {
        RecipeComment comment = this.getById(id);
        if (comment == null) {
            throw new BusinessException("评价不存在");
        }
        comment.setAuditStatus(status);
        this.updateById(comment);
        log.info("[UGC审核] 管理员将评价 {} 的状态修改为 {}", id, status == 1 ? "通过" : "驳回");
    }
}