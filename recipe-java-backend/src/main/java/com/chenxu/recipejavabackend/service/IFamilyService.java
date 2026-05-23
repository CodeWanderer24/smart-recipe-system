package com.chenxu.recipejavabackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.chenxu.recipejavabackend.dto.FamilyAddDTO;
import com.chenxu.recipejavabackend.dto.FamilyQueryDTO;
import com.chenxu.recipejavabackend.dto.FamilyUpdateDTO;
import com.chenxu.recipejavabackend.entity.Family;
import com.chenxu.recipejavabackend.vo.FamilyDetailVO;
import com.chenxu.recipejavabackend.vo.FamilyVO;

/**
 * 家庭组基础业务服务层接口
 *
 * @author chenxu
 */
public interface IFamilyService extends IService<Family> {

    /**
     * 分页查询家庭组列表（带创建者昵称回显）
     *
     * @param query 查询参数
     * @return 分页结果
     */
    IPage<FamilyVO> pageFamilies(FamilyQueryDTO query);

    /**
     * 获取家庭详情及家庭成员列表
     *
     * @param id 家庭ID
     * @return 包含成员列表的家庭详情VO
     */
    FamilyDetailVO getFamilyDetail(Long id);

    /**
     * 一键获取家庭全局饮食红线并集分析
     * 
     * @param id 家庭ID
     * @return 包含全局过敏原、禁忌词汇等的对象
     */
    com.chenxu.recipejavabackend.vo.FamilyGlobalRestrictionVO getFamilyGlobalRestrictions(Long id);

    /**
     * 管理员手动创建家庭
     * 
     * @param dto 家庭新增参数
     */
    void addFamily(FamilyAddDTO dto);

    /**
     * 管理员局部修改家庭信息
     * 
     * @param dto 家庭更新参数
     */
    void updateFamily(FamilyUpdateDTO dto);
}
