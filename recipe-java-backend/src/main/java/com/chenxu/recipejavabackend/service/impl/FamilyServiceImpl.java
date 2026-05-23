package com.chenxu.recipejavabackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chenxu.recipejavabackend.dto.FamilyAddDTO;
import com.chenxu.recipejavabackend.dto.FamilyQueryDTO;
import com.chenxu.recipejavabackend.dto.FamilyUpdateDTO;
import com.chenxu.recipejavabackend.entity.Family;
import com.chenxu.recipejavabackend.entity.FamilyMember;
import com.chenxu.recipejavabackend.entity.SysUser;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.FamilyMapper;
import com.chenxu.recipejavabackend.mapper.FamilyMemberMapper;
import com.chenxu.recipejavabackend.service.IFamilyService;
import com.chenxu.recipejavabackend.service.ISysUserService;
import com.chenxu.recipejavabackend.vo.FamilyDetailVO;
import com.chenxu.recipejavabackend.vo.FamilyVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 家庭组业务层实现类
 *
 * @author chenxu
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FamilyServiceImpl extends ServiceImpl<FamilyMapper, Family> implements IFamilyService {

    private final ISysUserService sysUserService;
    private final FamilyMemberMapper familyMemberMapper;
    private final com.chenxu.recipejavabackend.mapper.MemberDietaryProfileMapper memberDietaryProfileMapper;

    @Override
    public IPage<FamilyVO> pageFamilies(FamilyQueryDTO query) {
        LambdaQueryWrapper<Family> wrapper = new LambdaQueryWrapper<>();

        // 按家庭名称模糊查询
        if (query.getFamilyName() != null && !query.getFamilyName().isBlank()) {
            wrapper.like(Family::getFamilyName, query.getFamilyName());
        }

        // 默认按创建时间倒序
        wrapper.orderByDesc(Family::getCreateTime);

        // 1. 查询出原实体分页结果
        Page<Family> entityPage = this.page(new Page<>(query.getPageNo(), query.getPageSize()), wrapper);
        if (entityPage.getRecords().isEmpty()) {
            return new Page<>();
        }

        // 2. 收集该页内所有不重复的 creator_id
        List<Long> creatorIds = entityPage.getRecords().stream()
                .map(Family::getCreatorId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        // 3. 批量查询 SysUser 表并构造以 ID 为 key 的 Map，避免 N+1
        Map<Long, String> userNicknameMap = Collections.emptyMap();
        if (!creatorIds.isEmpty()) {
            userNicknameMap = sysUserService.listByIds(creatorIds).stream()
                    .collect(Collectors.toMap(SysUser::getId, SysUser::getNickname));
        }

        // 4. 将查到的昵称组装进 FamilyVO 中返回
        Page<FamilyVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        final Map<Long, String> finalMap = userNicknameMap; // 为了进 lambda 这里需 final 取局部变量

        List<FamilyVO> voList = entityPage.getRecords().stream().map(family -> {
            FamilyVO vo = new FamilyVO();
            BeanUtils.copyProperties(family, vo);

            // 组装昵称，如果找不到则默认空字符串
            vo.setCreatorNickname(finalMap.getOrDefault(family.getCreatorId(), "未知用户"));
            return vo;
        }).collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public FamilyDetailVO getFamilyDetail(Long id) {
        // 1. 获取家庭基础信息
        Family family = this.getById(id);
        if (family == null) {
            throw new BusinessException("家庭组不存在或已被解散");
        }

        FamilyDetailVO detailVO = new FamilyDetailVO();
        BeanUtils.copyProperties(family, detailVO);

        // 2. 获取并组装创建者昵称
        if (family.getCreatorId() != null) {
            SysUser creator = sysUserService.getById(family.getCreatorId());
            detailVO.setCreatorNickname(creator != null ? creator.getNickname() : "未知用户");
        }

        // 3. 获取家庭下的所有成员列表（一对多）
        LambdaQueryWrapper<FamilyMember> memberWrapper = new LambdaQueryWrapper<>();
        memberWrapper.eq(FamilyMember::getFamilyId, id);
        // 通常成员列表不需要分页，人数有限
        List<FamilyMember> members = familyMemberMapper.selectList(memberWrapper);

        detailVO.setMembers(members);

        return detailVO;
    }

    @Override
    public com.chenxu.recipejavabackend.vo.FamilyGlobalRestrictionVO getFamilyGlobalRestrictions(Long id) {
        // 1. 校验家庭
        Family family = this.getById(id);
        if (family == null) {
            throw new BusinessException(400, "家庭组不存在，ID: " + id);
        }

        // 2. 查出全部成员ID
        LambdaQueryWrapper<FamilyMember> memberWrapper = new LambdaQueryWrapper<>();
        memberWrapper.eq(FamilyMember::getFamilyId, id);
        List<FamilyMember> members = familyMemberMapper.selectList(memberWrapper);
        if (members.isEmpty()) {
            com.chenxu.recipejavabackend.vo.FamilyGlobalRestrictionVO emptyVO = new com.chenxu.recipejavabackend.vo.FamilyGlobalRestrictionVO();
            emptyVO.setGlobalAllergens(java.util.Collections.emptySet());
            emptyVO.setGlobalPickyEatingList(java.util.Collections.emptySet());
            emptyVO.setGlobalChronicDiseases(java.util.Collections.emptySet());
            emptyVO.setAnalyzedMemberCount(0);
            return emptyVO;
        }

        List<Long> memberIds = members.stream().map(FamilyMember::getId).collect(Collectors.toList());

        // 3. 查出画像
        LambdaQueryWrapper<com.chenxu.recipejavabackend.entity.MemberDietaryProfile> profileWrapper = new LambdaQueryWrapper<>();
        profileWrapper.in(com.chenxu.recipejavabackend.entity.MemberDietaryProfile::getMemberId, memberIds);
        List<com.chenxu.recipejavabackend.entity.MemberDietaryProfile> profiles = memberDietaryProfileMapper
                .selectList(profileWrapper);

        // 4. 汇总做并集
        Set<String> allergenSet = new java.util.HashSet<>();
        Set<String> pickyEatingSet = new java.util.HashSet<>();
        Set<String> chronicDiseaseSet = new java.util.HashSet<>();

        for (com.chenxu.recipejavabackend.entity.MemberDietaryProfile profile : profiles) {
            if (profile.getAllergens() != null) {
                allergenSet.addAll(profile.getAllergens());
            }
            if (profile.getPickyEatingList() != null) {
                pickyEatingSet.addAll(profile.getPickyEatingList());
            }
            if (profile.getChronicDiseases() != null) {
                chronicDiseaseSet.addAll(profile.getChronicDiseases());
            }
        }

        // 5. 组装VO
        com.chenxu.recipejavabackend.vo.FamilyGlobalRestrictionVO vo = new com.chenxu.recipejavabackend.vo.FamilyGlobalRestrictionVO();
        vo.setGlobalAllergens(allergenSet);
        vo.setGlobalPickyEatingList(pickyEatingSet);
        vo.setGlobalChronicDiseases(chronicDiseaseSet);
        vo.setAnalyzedMemberCount(members.size());

        return vo;
    }

    @Override
    public void addFamily(FamilyAddDTO dto) {
        // 1. 校验创建者是否存在
        SysUser creator = sysUserService.getById(dto.getCreatorId());
        if (creator == null) {
            throw new BusinessException("创建者不存在，ID: " + dto.getCreatorId());
        }

        // 2. 检查该用户是否已拥有家庭（一用户一家庭）
        LambdaQueryWrapper<Family> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Family::getCreatorId, dto.getCreatorId());
        Family existingFamily = this.getOne(wrapper);
        if (existingFamily != null) {
            throw new BusinessException("该用户已拥有家庭，ID: " + existingFamily.getId());
        }

        // 3. 创建家庭实体
        Family family = new Family();
        family.setCreatorId(dto.getCreatorId());
        family.setFamilyName(dto.getFamilyName());
        family.setKitchenAppliances(dto.getKitchenAppliances());

        // 4. 保存入库
        this.save(family);
        log.info("【管理员创建家庭】为用户 {} 创建家庭成功，家庭名称: {}, ID: {}", 
                dto.getCreatorId(), dto.getFamilyName(), family.getId());
    }

    @Override
    public void updateFamily(FamilyUpdateDTO dto) {
        // 1. 校验家庭是否存在
        Family existingFamily = this.getById(dto.getId());
        if (existingFamily == null) {
            throw new BusinessException("家庭不存在，ID: " + dto.getId());
        }

        // 2. 创建空的 Family 实体，只设置待修改字段（局部更新）
        Family updateFamily = new Family();
        updateFamily.setId(dto.getId());
        updateFamily.setFamilyName(dto.getFamilyName());
        updateFamily.setKitchenAppliances(dto.getKitchenAppliances());

        // 3. 局部更新
        this.updateById(updateFamily);
        log.info("【管理员更新家庭】更新家庭成功，家庭ID: {}, 新名称: {}", 
                dto.getId(), dto.getFamilyName());
    }
}
