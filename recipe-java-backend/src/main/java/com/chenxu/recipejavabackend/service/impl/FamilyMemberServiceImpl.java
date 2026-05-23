package com.chenxu.recipejavabackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chenxu.recipejavabackend.dto.MemberSaveDTO;
import com.chenxu.recipejavabackend.entity.FamilyMember;
import com.chenxu.recipejavabackend.entity.MemberDietaryProfile;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.mapper.FamilyMemberMapper;
import com.chenxu.recipejavabackend.mapper.MemberDietaryProfileMapper;
import com.chenxu.recipejavabackend.service.IFamilyMemberService;
import com.chenxu.recipejavabackend.vo.MemberProfileVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 家庭成员聚合服务实现类
 *
 * @author chenxu
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FamilyMemberServiceImpl extends ServiceImpl<FamilyMemberMapper, FamilyMember>
        implements IFamilyMemberService {

    private final MemberDietaryProfileMapper profileMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdateMember(MemberSaveDTO dto) {
        // 1. 拆解并保存基础生理信息（表3）
        FamilyMember member = new FamilyMember();
        BeanUtils.copyProperties(dto, member);

        // saveOrUpdate 依靠 MyBatis-Plus 自动判断 id 是否为空执行 Insert/Update
        this.saveOrUpdate(member);

        // 此时无论是 Insert 还是 Update，member.getId() 都有值了
        Long finalMemberId = member.getId();

        // 2. 拆解并保存饮食画像与病理（表4）
        MemberDietaryProfile profile = new MemberDietaryProfile();
        BeanUtils.copyProperties(dto, profile);
        // 强制一对一外键关联
        profile.setMemberId(finalMemberId);

        MemberDietaryProfile existProfile = profileMapper.selectById(finalMemberId);
        if (existProfile == null) {
            profileMapper.insert(profile);
            log.info("[家庭成员] 新增成员画像成功, memberId: {}", finalMemberId);
        } else {
            profileMapper.updateById(profile);
            log.info("[家庭成员] 修改成员画像成功, memberId: {}", finalMemberId);
        }
    }

    @Override
    public MemberProfileVO getMemberProfile(Long id) {
        // 1. 获取基础生理信息
        FamilyMember member = this.getById(id);
        if (member == null) {
            throw new BusinessException("该家庭成员不存在");
        }

        MemberProfileVO vo = new MemberProfileVO();
        BeanUtils.copyProperties(member, vo);

        // 2. 获取饮食画像
        MemberDietaryProfile profile = profileMapper.selectById(id);
        if (profile != null) {
            BeanUtils.copyProperties(profile, vo);
        }

        // 3. 核心清洗步骤：把为空的 JSON 字段统统置为空数组，拯救前端 v-for
        vo.sanitizeNullLists();

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMemberBasicMetrics(com.chenxu.recipejavabackend.dto.MemberBasicUpdateDTO dto) {
        FamilyMember member = this.getById(dto.getId());
        if (member == null) {
            throw new BusinessException(400, "家庭成员不存在，ID: " + dto.getId());
        }

        // 局部更新体征
        FamilyMember updateEntity = new FamilyMember();
        updateEntity.setId(dto.getId());
        updateEntity.setHeight(dto.getHeight());
        updateEntity.setWeight(dto.getWeight());
        updateEntity.setActivityLevel(dto.getActivityLevel());
        this.updateById(updateEntity);

        log.info("[家庭成员] 局部更新基础生理指标成功, memberId: {}", dto.getId());
        // TODO: (未来扩展) 基于新的身高体重重新计算该成员基础代谢(BMR)及每日总能量消耗(TDEE)，
        // 甚至发布事件重新匹配食谱建议。
    }
}
