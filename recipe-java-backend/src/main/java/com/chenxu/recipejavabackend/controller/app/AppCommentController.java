package com.chenxu.recipejavabackend.controller.app;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.CommentSubmitDTO;
import com.chenxu.recipejavabackend.service.IRecipeCommentService;
import com.chenxu.recipejavabackend.vo.RecipeCommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/app/comment")
@RequiredArgsConstructor
@Tag(name = "App-评价管理", description = "C端用户食谱评价相关接口")
public class AppCommentController {

    private final IRecipeCommentService recipeCommentService;

    @PostMapping("/submit")
    @SaCheckLogin
    @Operation(summary = "提交评价", description = "提交食谱的星级评分与文字/图片评价（默认待审核状态）")
    public Result<Void> submit(@Valid @RequestBody CommentSubmitDTO dto) {
        recipeCommentService.submitComment(dto);
        return Result.success("评价提交成功，等待审核", null);
    }

    @GetMapping("/list/{recipeId}")
    @Operation(summary = "获取食谱评价列表", description = "获取某食谱下所有已通过审核的评价")
    public Result<List<RecipeCommentVO>> getList(@PathVariable Long recipeId) {
        List<RecipeCommentVO> list = recipeCommentService.getApprovedComments(recipeId);
        return Result.success(list);
    }
}