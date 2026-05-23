package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Set;

/**
 * 家庭全局饮食禁忌分析 VO
 * 
 * 汇总了家庭内所有成员的：
 * 1. 绝对红线：过敏原 (allergens)
 * 2. 忌口词汇：挑食清单 (pickyEatingList)
 * 3. 慢性病约束：(chronicDiseases)
 * 将这些清单全部做并集处理，供前端作为点餐/做饭时的安全底线校验。
 */
@Data
@Schema(name = "FamilyGlobalRestrictionVO", description = "家庭全局饮食禁忌分析")
public class FamilyGlobalRestrictionVO {

    @Schema(description = "全局过敏原并集（绝对红线）")
    private Set<String> globalAllergens;

    @Schema(description = "全局挑食清单并集（建议避开）")
    private Set<String> globalPickyEatingList;

    @Schema(description = "全局慢性病防范病种并集")
    private Set<String> globalChronicDiseases;

    @Schema(description = "分析涉及的成员总数")
    private int analyzedMemberCount;
}
