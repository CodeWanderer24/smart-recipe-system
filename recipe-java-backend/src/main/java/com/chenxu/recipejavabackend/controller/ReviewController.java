package com.chenxu.recipejavabackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.ReviewQueryDTO;
import com.chenxu.recipejavabackend.service.IRecipeCommentService;
import com.chenxu.recipejavabackend.vo.RecipeCommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/review")
@RequiredArgsConstructor
@Tag(name = "管理端-评价管理", description = "供Web管理端审核和管控UGC评价")
public class ReviewController {

    private final IRecipeCommentService recipeCommentService;

    @GetMapping("/audit/page")
    @Operation(summary = "分页查询审核列表", description = "获取待审核（或已审核）的食谱评价")
    public Result<IPage<RecipeCommentVO>> pageReviewAudit(ReviewQueryDTO query) {
        return Result.success(recipeCommentService.pageReviewAudit(query));
    }

    @PutMapping("/audit/status/{id}/{status}")
    @Operation(summary = "更新审核状态", description = "状态：1=通过，2=驳回")
    public Result<Void> updateAuditStatus(@PathVariable Long id, @PathVariable Integer status) {
        recipeCommentService.updateAuditStatus(id, status);
        return Result.success("操作成功", null);
    }
}