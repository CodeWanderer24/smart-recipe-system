package com.chenxu.recipejavabackend.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.AppFamilyUpdateDTO;
import com.chenxu.recipejavabackend.dto.MemberSaveDTO;
import com.chenxu.recipejavabackend.service.IAppFamilyService;
import com.chenxu.recipejavabackend.service.IFamilyService;
import com.chenxu.recipejavabackend.vo.AppFamilyVO;
import com.chenxu.recipejavabackend.vo.FamilyGlobalRestrictionVO;
import com.chenxu.recipejavabackend.vo.MemberProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * C 端小程序家庭管理控制器
 * <p>
 * 安全边界：所有接口从 Sa-Token 取当前用户 ID，只操作"自己的"家庭数据。
 * 区别于 Web 端管理员可查看所有家庭（{@link FamilyController}）。
 * <p>
 * 接口概览：
 * <ul>
 * <li>{@code GET    /api/app/family/my} — 获取我的家庭（自动创建 + 级联成员画像）</li>
 * <li>{@code POST   /api/app/member/save} — 保存/更新家庭成员（含越权校验）</li>
 * <li>{@code DELETE /api/app/member/delete/{id}} — 删除家庭成员（含越权校验）</li>
 * </ul>
 *
 * @author chenxu
 */
@RestController
@RequestMapping("/app")
@RequiredArgsConstructor
@Tag(name = "C端家庭管理", description = "小程序端家庭与成员管理（仅操作当前用户的家庭）")
public class AppFamilyController {

    private final IAppFamilyService appFamilyService;
    private final IFamilyService familyService;

    // =================== 家庭查询 ===================

    /**
     * 获取"我的家庭"
     * <p>
     * 从 Token 中自动识别当前用户，查询其名下唯一的家庭信息。
     * 若用户从未创建过家庭，后端将自动创建一个默认家庭（"XX的家"）。
     * 返回的成员列表包含完整饮食画像（健康目标、过敏原、口味偏好等），
     * 而非 Web 管理端的基础信息。
     *
     * @return 家庭信息 + 成员完整画像列表
     */
    @Operation(summary = "获取我的家庭", description = "Token 鉴权自动识别用户。首次访问自动创建默认家庭。返回含完整饮食画像的成员列表。")
    @GetMapping("/family/my")
    public Result<AppFamilyVO> getMyFamily() {
        return Result.success(appFamilyService.getMyFamily());
    }

    /**
     * 获取当前用户家庭成员列表
     * <p>
     * 从 Token 中自动识别当前用户，查询其家庭下所有成员的完整画像信息。
     * 若用户从未创建过家庭，后端将自动创建一个默认家庭，返回空成员列表。
     *
     * @return 成员画像列表
     */
    @Operation(summary = "获取我的家庭成员列表", description = "Token 鉴权自动识别用户。返回当前用户家庭下所有成员的完整画像信息。")
    @GetMapping("/family/members")
    public Result<List<MemberProfileVO>> getMyFamilyMembers() {
        return Result.success(appFamilyService.getMyFamilyMembers());
    }

    /**
     * 更新"我的家庭"信息
     * <p>
     * 从 Token 中自动识别当前用户，更新其名下家庭的名称和厨房硬件设施。
     * 若用户从未创建过家庭，后端将自动创建一个默认家庭。
     *
     * @param dto 家庭更新参数
     * @return 操作成功
     */
    @Operation(summary = "更新我的家庭", description = "Token 鉴权自动识别用户。更新家庭名称和厨房硬件设施。")
    @PutMapping("/family/update")
    public Result<Void> updateMyFamily(@Valid @RequestBody AppFamilyUpdateDTO dto) {
        appFamilyService.updateMyFamily(dto);
        return Result.success("家庭信息更新成功", null);
    }

    /**
     * 获取单个成员画像详情（带越权校验）
     * <p>
     * 从 Token 中自动识别当前用户，查询指定成员的完整画像信息。
     * 含越权校验：只能查询自己家庭下的成员。
     *
     * @param id 成员 ID
     * @return 成员完整画像信息
     */
    @Operation(summary = "获取成员详情", description = "Token 鉴权自动识别用户。含越权校验：只能查询自己家庭下的成员。")
    @GetMapping("/member/detail/{id}")
    public Result<MemberProfileVO> getMemberDetail(
            @Parameter(description = "成员ID", required = true) @PathVariable Long id) {
        return Result.success(appFamilyService.getMemberDetailWithAuth(id));
    }

    /**
     * 获取家庭全局饮食红线分析
     * <p>
     * 从 Token 中自动识别当前用户，查询其家庭的全局饮食限制（所有成员过敏原、挑食、慢性病的并集）。
     * 该接口主要为 AI 智能配餐提供输入数据。
     *
     * @return 家庭全局饮食限制信息
     */
    @Operation(summary = "获取家庭全局饮食红线", description = "Token 鉴权自动识别用户。返回家庭所有成员的饮食限制并集，用于AI配餐。")
    @GetMapping("/family/global-restrictions")
    public Result<FamilyGlobalRestrictionVO> getFamilyGlobalRestrictions() {
        AppFamilyVO familyInfo = appFamilyService.getMyFamily();
        return Result.success(familyService.getFamilyGlobalRestrictions(familyInfo.getFamilyId()));
    }

    // =================== 成员增删改 ===================

    /**
     * 保存或更新家庭成员
     * <p>
     * 含越权校验：后端会验证 familyId 归属当前用户。
     * 若 DTO 不传 familyId，后端自动填入当前用户的家庭 ID。
     * 复用 Web 端的 {@link MemberSaveDTO}，聚合了 family_member + member_dietary_profile
     * 全字段。
     *
     * @param dto 成员聚合保存 DTO（id 为空=新增，不为空=修改）
     * @return 操作成功
     */
    @Operation(summary = "保存/更新家庭成员", description = "聚合保存基础信息+饮食画像。含越权校验：familyId 必须属于当前用户。id 为空=新增，不为空=修改。")
    @PostMapping("/member/save")
    public Result<Void> saveMember(@Valid @RequestBody MemberSaveDTO dto) {
        appFamilyService.saveMemberWithAuth(dto);
        return Result.success("成员保存成功", null);
    }

    /**
     * 删除家庭成员
     * <p>
     * 含越权校验：只能删除当前用户家庭下的成员。
     *
     * @param id 成员 ID
     * @return 操作成功
     */
    @Operation(summary = "删除家庭成员", description = "物理删除。含越权校验：只能删除自己家庭下的成员。")
    @DeleteMapping("/member/delete/{id}")
    public Result<Void> deleteMember(
            @Parameter(description = "成员ID", required = true) @PathVariable Long id) {
        appFamilyService.deleteMemberWithAuth(id);
        return Result.success("成员删除成功", null);
    }
}
