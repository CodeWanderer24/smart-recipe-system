package com.chenxu.recipejavabackend.controller;

import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.MemberSaveDTO;
import com.chenxu.recipejavabackend.service.IFamilyMemberService;
import com.chenxu.recipejavabackend.vo.MemberProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 家庭成员档案管理控制器
 * <p>
 * 提供给 Web 端管理员使用，用于录入或修改极度复杂的家庭成员体征与饮食画像。
 *
 * @author chenxu
 */
@RestController
@RequestMapping("/member")
@RequiredArgsConstructor
@Tag(name = "家庭成员档案管理", description = "供Web端录入与维护成员极其复杂的生理与饮食画像字典结构")
public class FamilyMemberController {

    private final IFamilyMemberService familyMemberService;

    @Operation(summary = "保存或修改家庭成员", description = "传入聚合了生理表和画像表的超级DTO。后端会开启事务，自动切割数据落库两张表。")
    @PostMapping("/save")
    public Result<Void> saveOrUpdateMember(@Valid @RequestBody MemberSaveDTO dto) {
        familyMemberService.saveOrUpdateMember(dto);
        return Result.success();
    }

    @Operation(summary = "查询家庭成员画像详情", description = "内部联查两张表，并将为空的 JSON 数组洗配为 []，防止前端 Vue 渲染报错。")
    @Parameter(name = "id", description = "成员的唯一ID", required = true)
    @GetMapping("/profile/{id}")
    public Result<MemberProfileVO> getMemberProfile(@PathVariable Long id) {
        return Result.success(familyMemberService.getMemberProfile(id));
    }

    @Operation(summary = "局部更新成员基础体征", description = "只更新身高、体重、活动强度等高频变动字段。")
    @PutMapping("/metrics")
    public Result<Void> updateBasicMetrics(
            @Valid @RequestBody com.chenxu.recipejavabackend.dto.MemberBasicUpdateDTO dto) {
        familyMemberService.updateMemberBasicMetrics(dto);
        return Result.success();
    }
}
