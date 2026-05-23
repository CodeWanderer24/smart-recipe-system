package com.chenxu.recipejavabackend.vo;

import com.chenxu.recipejavabackend.entity.FamilyMember;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 家庭组聚合详情 VO
 * <p>
 * 包含家庭组基础信息（含创建者昵称），以及关联的1对多家庭成员列表。
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(name = "FamilyDetailVO", description = "家庭组完整详情对象（包含成员列表）")
public class FamilyDetailVO extends FamilyVO {

    @Schema(description = "该家庭下的所有成员基础信息列表")
    private List<FamilyMember> members;
}
