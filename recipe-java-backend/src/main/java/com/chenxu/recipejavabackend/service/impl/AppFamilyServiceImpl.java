package com.chenxu.recipejavabackend.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chenxu.recipejavabackend.dto.AppFamilyUpdateDTO;
import com.chenxu.recipejavabackend.dto.MemberSaveDTO;
import com.chenxu.recipejavabackend.entity.Family;
import com.chenxu.recipejavabackend.entity.FamilyMember;
import com.chenxu.recipejavabackend.entity.SysUser;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.FamilyMapper;
import com.chenxu.recipejavabackend.mapper.FamilyMemberMapper;
import com.chenxu.recipejavabackend.mapper.SysUserMapper;
import com.chenxu.recipejavabackend.service.IAppFamilyService;
import com.chenxu.recipejavabackend.service.IFamilyMemberService;
import com.chenxu.recipejavabackend.vo.AppFamilyVO;
import com.chenxu.recipejavabackend.vo.MemberProfileVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * C 端小程序家庭管理 Service 实现类
 * <p>
 * 核心安全原则：所有操作均基于当前登录用户 Token 获取 userId，
 * 禁止前端传入任意 userId/familyId 进行越权访问。
 *
 * @author chenxu
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppFamilyServiceImpl implements IAppFamilyService {

    private final FamilyMapper familyMapper;
    private final FamilyMemberMapper familyMemberMapper;
    private final SysUserMapper sysUserMapper;
    private final IFamilyMemberService familyMemberService;

    // ========================== 获取"我的家庭成员列表" ==========================

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<MemberProfileVO> getMyFamilyMembers() {
        Long currentUserId = StpUtil.getLoginIdAsLong();

        Family family = familyMapper.selectOne(
                new LambdaQueryWrapper<Family>()
                        .eq(Family::getCreatorId, currentUserId)
                        .last("LIMIT 1"));

        if (family == null) {
            family = autoCreateFamily(currentUserId);
            return Collections.emptyList();
        }

        List<FamilyMember> memberList = familyMemberMapper.selectList(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, family.getId())
                        .orderByAsc(FamilyMember::getId));

        if (memberList == null || memberList.isEmpty()) {
            return Collections.emptyList();
        }

        return memberList.stream()
                .map(m -> familyMemberService.getMemberProfile(m.getId()))
                .collect(Collectors.toList());
    }

    // ========================== 获取"我的家庭" ==========================

    /**
     * {@inheritDoc}
     * <p>
     * 实现细节：
     * <ol>
     * <li>通过 {@code StpUtil.getLoginIdAsLong()} 获取当前登录用户 ID。</li>
     * <li>查询 {@code family} 表中 {@code creator_id = currentUserId} 且未被逻辑删除的记录。</li>
     * <li>若不存在 → 自动创建默认家庭（名称="XX的家"，XX取自用户昵称）。</li>
     * <li>查询家庭下所有成员 ID → 逐个调用 {@link IFamilyMemberService#getMemberProfile(Long)}
     * 获取含饮食画像的完整 {@link MemberProfileVO}。</li>
     * </ol>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppFamilyVO getMyFamily() {
        Long currentUserId = StpUtil.getLoginIdAsLong();

        // 1. 查询"我的家庭"
        Family family = familyMapper.selectOne(
                new LambdaQueryWrapper<Family>()
                        .eq(Family::getCreatorId, currentUserId)
                        .last("LIMIT 1"));

        // 2. 不存在 → 自动创建默认家庭
        if (family == null) {
            family = autoCreateFamily(currentUserId);
        }

        // 3. 查询该家庭下所有成员（基础信息）
        List<FamilyMember> memberList = familyMemberMapper.selectList(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, family.getId())
                        .orderByAsc(FamilyMember::getId));

        // 4. 逐个获取含画像的完整 Profile
        List<MemberProfileVO> profileList;
        if (memberList == null || memberList.isEmpty()) {
            profileList = Collections.emptyList();
        } else {
            profileList = memberList.stream()
                    .map(m -> familyMemberService.getMemberProfile(m.getId()))
                    .collect(Collectors.toList());
        }

        // 5. 组装 VO 返回
        return AppFamilyVO.builder()
                .familyId(family.getId())
                .familyName(family.getFamilyName())
                .kitchenAppliances(family.getKitchenAppliances() != null
                        ? family.getKitchenAppliances()
                        : Collections.emptyList())
                .createTime(family.getCreateTime())
                .members(profileList)
                .build();
    }

    // ========================== 保存成员（含越权校验） ==========================

    /**
     * {@inheritDoc}
     * <p>
     * 越权校验逻辑：
     * <ul>
     * <li>如果 DTO 中有 familyId → 校验该 family 的 creator_id 是否等于当前用户。</li>
     * <li>如果 DTO 中无 familyId → 自动填入当前用户的家庭 ID（若无家庭则自动创建）。</li>
     * </ul>
     * 校验通过后委托给已有的 {@link IFamilyMemberService#saveOrUpdateMember(MemberSaveDTO)}。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMemberWithAuth(MemberSaveDTO dto) {
        Long currentUserId = StpUtil.getLoginIdAsLong();

        if (dto.getFamilyId() != null) {
            // 有 familyId → 校验归属权
            checkFamilyOwnership(dto.getFamilyId(), currentUserId);
        } else {
            // 无 familyId → 自动获取或创建并填入
            Family myFamily = getOrCreateFamily(currentUserId);
            dto.setFamilyId(myFamily.getId());
        }

        // 如果是修改（id 不为空），还需校验该成员确实属于这个家庭
        if (dto.getId() != null) {
            FamilyMember existing = familyMemberMapper.selectById(dto.getId());
            if (existing == null) {
                throw new BusinessException("成员不存在，ID: " + dto.getId());
            }
            if (!existing.getFamilyId().equals(dto.getFamilyId())) {
                throw new BusinessException("无权操作该成员");
            }
        }

        // 校验通过，委托给已有的 Service 实现
        familyMemberService.saveOrUpdateMember(dto);
    }

    // ========================== 删除成员（含越权校验） ==========================

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMemberWithAuth(Long memberId) {
        Long currentUserId = StpUtil.getLoginIdAsLong();

        // 1. 查询成员是否存在
        FamilyMember member = familyMemberMapper.selectById(memberId);
        if (member == null) {
            throw new BusinessException("成员不存在，ID: " + memberId);
        }

        // 2. 校验该成员所属家庭是否归属当前用户
        checkFamilyOwnership(member.getFamilyId(), currentUserId);

        // 3. 删除成员（物理删除）
        familyMemberMapper.deleteById(memberId);
        log.info("【C端删除成员】用户 {} 删除了成员 {}（家庭 {}）", currentUserId, memberId, member.getFamilyId());
    }

    /**
     * {@inheritDoc}
     * <p>
     * 实现细节：
     * <ol>
     * <li>通过 {@code StpUtil.getLoginIdAsLong()} 获取当前登录用户 ID。</li>
     * <li>查询 {@code family} 表中 {@code creator_id = currentUserId} 且未被逻辑删除的记录。</li>
     * <li>若不存在 → 自动创建默认家庭。</li>
     * <li>构建只包含 id, familyName, kitchenAppliances 的 Family 实体。</li>
     * <li>调用 {@code familyMapper.updateById()} 进行局部更新。</li>
     * </ol>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMyFamily(AppFamilyUpdateDTO dto) {
        Long currentUserId = StpUtil.getLoginIdAsLong();

        // 1. 获取或创建家庭
        Family family = getOrCreateFamily(currentUserId);

        // 2. 构建更新实体
        Family updateFamily = new Family();
        updateFamily.setId(family.getId());
        updateFamily.setFamilyName(dto.getFamilyName());
        updateFamily.setKitchenAppliances(dto.getKitchenAppliances());

        // 3. 局部更新
        familyMapper.updateById(updateFamily);
        log.info("【C端更新家庭】用户 {} 更新了家庭 {} 的信息", currentUserId, family.getId());
    }

    /**
     * {@inheritDoc}
     * <p>
     * 实现细节：
     * <ol>
     * <li>通过 {@code StpUtil.getLoginIdAsLong()} 获取当前登录用户 ID。</li>
     * <li>根据 memberId 查询 FamilyMember，获取其 familyId。</li>
     * <li>调用 {@code checkFamilyOwnership(familyId, currentUserId)} 检查该家庭是否属于当前用户。</li>
     * <li>校验通过后，调用 {@code familyMemberService.getMemberProfile(memberId)} 返回完整数据。</li>
     * </ol>
     */
    @Override
    public MemberProfileVO getMemberDetailWithAuth(Long memberId) {
        Long currentUserId = StpUtil.getLoginIdAsLong();

        // 1. 查询成员是否存在
        FamilyMember member = familyMemberMapper.selectById(memberId);
        if (member == null) {
            throw new BusinessException("成员不存在，ID: " + memberId);
        }

        // 2. 校验该成员所属家庭是否归属当前用户
        checkFamilyOwnership(member.getFamilyId(), currentUserId);

        // 3. 返回完整成员画像
        return familyMemberService.getMemberProfile(memberId);
    }

    // ========================== 私有工具方法 ==========================

    /**
     * 检查指定家庭是否归属当前用户，不归属则抛出业务异常
     *
     * @param familyId      家庭 ID
     * @param currentUserId 当前登录用户 ID
     */
    private void checkFamilyOwnership(Long familyId, Long currentUserId) {
        Family family = familyMapper.selectById(familyId);
        if (family == null) {
            throw new BusinessException("家庭不存在，ID: " + familyId);
        }
        if (!family.getCreatorId().equals(currentUserId)) {
            throw new BusinessException("无权操作该家庭的成员数据");
        }
    }

    /**
     * 获取用户的家庭，若不存在则自动创建
     *
     * @param currentUserId 当前登录用户 ID
     * @return 用户的家庭实体
     */
    private Family getOrCreateFamily(Long currentUserId) {
        Family family = familyMapper.selectOne(
                new LambdaQueryWrapper<Family>()
                        .eq(Family::getCreatorId, currentUserId)
                        .last("LIMIT 1"));
        if (family == null) {
            family = autoCreateFamily(currentUserId);
        }
        return family;
    }

    /**
     * 自动为新用户创建默认家庭
     * <p>
     * 家庭名称格式："{用户昵称}的家"，如"用户8888的家"。
     * 厨房设施默认为空列表。
     *
     * @param userId 用户 ID
     * @return 新创建的 Family 实体（已入库，含 ID）
     */
    private Family autoCreateFamily(Long userId) {
        // 获取用户昵称
        SysUser user = sysUserMapper.selectById(userId);
        String nickname = (user != null && user.getNickname() != null)
                ? user.getNickname()
                : "用户";

        Family family = new Family();
        family.setCreatorId(userId);
        family.setFamilyName(nickname + "的家");
        family.setKitchenAppliances(new ArrayList<>());

        familyMapper.insert(family);
        log.info("【自动创建家庭】用户 {}（{}）自动创建家庭，ID: {}", userId, nickname, family.getId());
        return family;
    }
}
