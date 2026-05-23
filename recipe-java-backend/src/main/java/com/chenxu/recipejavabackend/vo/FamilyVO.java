package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.chenxu.recipejavabackend.entity.Family;

/**
 * 家庭组基础展示 VO
 * <p>
 * 继承自 Family 实体类，主要扩展了创建者的昵称回显，用于列表或通用展示。
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(name = "FamilyVO", description = "家庭组展示对象")
public class FamilyVO extends Family {

    /**
     * 创建者（群主）的 昵称 (来源于 sys_user 表)
     */
    @Schema(description = "创建者昵称")
    private String creatorNickname;
}
