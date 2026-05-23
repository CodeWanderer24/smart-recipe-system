package com.chenxu.recipejavabackend.service;

import com.chenxu.recipejavabackend.dto.AppFamilyUpdateDTO;
import com.chenxu.recipejavabackend.dto.MemberSaveDTO;
import com.chenxu.recipejavabackend.vo.AppFamilyVO;
import com.chenxu.recipejavabackend.vo.MemberProfileVO;

import java.util.List;

/**
 * C 端小程序家庭管理 Service 接口
 * <p>
 * 区别于 Web 端的 {@link IFamilyService}（管理员可查所有家庭），
 * C 端接口仅操作当前登录用户 自己的 家庭数据，保证数据隔离和安全。
 *
 * @author chenxu
 */
public interface IAppFamilyService {

    /**
     * 获取当前用户家庭成员列表（仅成员信息，不含家庭详情）
     * <p>
     * 业务规则：
     * <ol>
     * <li>从 Sa-Token 获取当前登录用户 ID。</li>
     * <li>查询该用户家庭下所有成员及其饮食画像。</li>
     * <li>若用户无家庭则自动创建默认家庭，返回空成员列表。</li>
     * </ol>
     *
     * @return 成员画像列表
     */
    List<MemberProfileVO> getMyFamilyMembers();

    /**
     * 获取"我的家庭"信息（含全部成员及画像）
     * <p>
     * 业务规则：
     * <ol>
     * <li>从 Sa-Token 获取当前登录用户 ID。</li>
     * <li>查询 family 表中 creator_id = currentUserId 的记录。</li>
     * <li>若不存在 → <b>自动创建</b>一个默认家庭（名称取用户昵称+"的家"）。</li>
     * <li>级联查询该家庭下所有成员（family_member）及其饮食画像（member_dietary_profile）。</li>
     * </ol>
     *
     * @return 家庭信息 + 成员画像列表
     */
    AppFamilyVO getMyFamily();

    /**
     * 更新"我的家庭"信息（家庭名称和厨房硬件设施）
     * <p>
     * 业务规则：
     * <ol>
     * <li>从 Sa-Token 获取当前登录用户 ID。</li>
     * <li>查询 family 表中 creator_id = currentUserId 的记录。</li>
     * <li>若不存在 → <b>自动创建</b>一个默认家庭。</li>
     * <li>更新家庭名称和厨房硬件设施。</li>
     * </ol>
     *
     * @param dto 家庭更新参数
     */
    void updateMyFamily(AppFamilyUpdateDTO dto);

    /**
     * 获取单个成员画像详情（带越权校验）
     * <p>
     * 业务规则：
     * <ol>
     * <li>从 Sa-Token 获取当前登录用户 ID。</li>
     * <li>根据 memberId 查询 FamilyMember，获取其 familyId。</li>
     * <li>调用 checkFamilyOwnership(familyId, currentUserId) 检查该家庭是否属于当前用户。</li>
     * <li>校验通过后，调用 familyMemberService.getMemberProfile(memberId) 返回完整数据。</li>
     * </ol>
     *
     * @param memberId 成员 ID
     * @return 成员完整画像信息
     */
    MemberProfileVO getMemberDetailWithAuth(Long memberId);

    /**
     * C 端保存/更新家庭成员（含越权校验）
     * <p>
     * 在调用已有的 {@link IFamilyMemberService#saveOrUpdateMember(MemberSaveDTO)} 之前，
     * 会先校验 DTO 中的 familyId 是否归属当前登录用户，防止越权操作（如 A 用户修改 B 用户的家庭成员）。
     *
     * @param dto 聚合了 family_member 和 member_dietary_profile 所有字段的超级 DTO
     */
    void saveMemberWithAuth(MemberSaveDTO dto);

    /**
     * C 端删除家庭成员（含越权校验）
     * <p>
     * 删除前校验该成员所属家庭是否归属当前登录用户。
     *
     * @param memberId 要删除的成员 ID
     */
    void deleteMemberWithAuth(Long memberId);
}
