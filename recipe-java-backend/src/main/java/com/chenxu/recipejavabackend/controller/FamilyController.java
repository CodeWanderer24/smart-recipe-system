package com.chenxu.recipejavabackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.FamilyAddDTO;
import com.chenxu.recipejavabackend.dto.FamilyQueryDTO;
import com.chenxu.recipejavabackend.dto.FamilyUpdateDTO;
import com.chenxu.recipejavabackend.service.IFamilyService;
import com.chenxu.recipejavabackend.vo.FamilyDetailVO;
import com.chenxu.recipejavabackend.vo.FamilyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 家庭组管理控制器
 * <p>
 * 提供给 Web 端管理员使用，用于查询管控家庭以及包含的成员记录。
 *
 * @author chenxu
 */
@RestController
@RequestMapping("/family")
@RequiredArgsConstructor
@Tag(name = "家庭组管理接口", description = "供Web管理端对家庭组进行核心盘点操作")
public class FamilyController {

    private final IFamilyService familyService;

    @Operation(summary = "分页查询家庭列表", description = "返回家庭组及其创建者昵称信息，按创建时间排序。")
    @GetMapping("/page")
    public Result<IPage<FamilyVO>> pageFamilies(FamilyQueryDTO query) {
        return Result.success(familyService.pageFamilies(query));
    }

    @Operation(summary = "查询家庭详情及成员名单", description = "包含1条家庭主信息，和挂载该家庭下所有的生理成员信息。")
    @Parameter(name = "id", description = "家庭ID", required = true)
    @GetMapping("/detail/{id}")
    public Result<FamilyDetailVO> getFamilyDetail(@PathVariable Long id) {
        return Result.success(familyService.getFamilyDetail(id));
    }

    @Operation(summary = "一键获取家庭全局饮食红线并集分析", description = "汇总家庭内所有成员的绝对红线（过敏原）、忌口词汇和慢性病约束。")
    @Parameter(name = "id", description = "家庭ID", required = true)
    @GetMapping("/global-restrictions/{id}")
    public Result<com.chenxu.recipejavabackend.vo.FamilyGlobalRestrictionVO> getFamilyGlobalRestrictions(
            @PathVariable Long id) {
        return Result.success(familyService.getFamilyGlobalRestrictions(id));
    }

    @Operation(summary = "管理员手动创建家庭", description = "为指定用户创建家庭，需校验用户存在性和一用户一家庭规则。")
    @PostMapping("/add")
    public Result<Void> addFamily(@Valid @RequestBody FamilyAddDTO dto) {
        familyService.addFamily(dto);
        return Result.success("家庭创建成功", null);
    }

    @Operation(summary = "管理员局部修改家庭信息", description = "局部更新家庭名称和厨房硬件设施，不修改归属关系等不可变字段。")
    @PutMapping("/update")
    public Result<Void> updateFamily(@Valid @RequestBody FamilyUpdateDTO dto) {
        familyService.updateFamily(dto);
        return Result.success("家庭更新成功", null);
    }

    @Operation(summary = "管理员解散家庭", description = "逻辑删除家庭，保留历史数据用于审计和分析。")
    @DeleteMapping("/delete/{id}")
    public Result<Void> deleteFamily(
            @Parameter(name = "id", description = "家庭ID", required = true) @PathVariable Long id) {
        if (!familyService.removeById(id)) {
            throw new com.chenxu.recipejavabackend.exception.BusinessException("家庭不存在或已被解散");
        }
        return Result.success("家庭解散成功", null);
    }
}
