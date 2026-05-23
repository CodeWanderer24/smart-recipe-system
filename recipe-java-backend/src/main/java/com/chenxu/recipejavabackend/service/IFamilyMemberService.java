package com.chenxu.recipejavabackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.chenxu.recipejavabackend.dto.MemberSaveDTO;
import com.chenxu.recipejavabackend.entity.FamilyMember;
import com.chenxu.recipejavabackend.vo.MemberProfileVO;

/**
 * 家庭成员基础生理层及画像聚合服务接口
 *
 * @author chenxu
 */
public interface IFamilyMemberService extends IService<FamilyMember> {

    /**
     * 保存或更新家庭成员（聚合基础信息与饮食画像）
     * <p>
     * 使用 @Transactional 保证两张表（family_member, member_dietary_profile）的原子性操作。
     *
     * @param dto 包含两表所有字段的超级DTO
     */
    void saveOrUpdateMember(MemberSaveDTO dto);

    /**
     * 获取指定成员的完整聚合画像
     * <p>
     * 联查 family_member 和 member_dietary_profile 组装返回，
     * 必须对 null 的 JSON 数组做兜底清洗，防止前端报错。
     *
     * @param id 成员ID (family_member.id / member_dietary_profile.member_id)
     * @return 洗净后的聚合 VO
     */
    MemberProfileVO getMemberProfile(Long id);

    /**
     * 局部更新成员基础生理指标
     *
     * @param dto 轻量级表单
     */
    void updateMemberBasicMetrics(com.chenxu.recipejavabackend.dto.MemberBasicUpdateDTO dto);
}
