package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * 家庭成员基础生理与饮食画像聚合展示 VO
 * <p>
 * 解决前端联表查询的痛点。特别处理了内部 JSON 字段的数据清洗，确保即便数据库是 null，到达前端也是能直接用 v-for 渲染的空数组 []。
 *
 * @author chenxu
 */
@Data
@Schema(name = "MemberProfileVO", description = "成员及画像聚合展示对象")
public class MemberProfileVO {

    @Schema(description = "成员ID")
    private Long id;

    @Schema(description = "所属家庭ID")
    private Long familyId;

    @Schema(description = "关联的系统用户ID")
    private Long userId;

    @Schema(description = "成员称呼")
    private String roleName;

    @Schema(description = "性别（1:男，0:女）")
    private Integer gender;

    @Schema(description = "出生日期")
    private LocalDate birthDate;

    @Schema(description = "身高（cm）")
    private BigDecimal height;

    @Schema(description = "体重（kg）")
    private BigDecimal weight;

    @Schema(description = "日常活动强度")
    private Integer activityLevel;

    @Schema(description = "特殊生理阶段")
    private Integer specialStage;

    @Schema(description = "核心健康目标")
    private List<String> healthGoals;

    @Schema(description = "慢性病史")
    private List<String> chronicDiseases;

    @Schema(description = "过敏原")
    private List<String> allergens;

    @Schema(description = "宗教/饮食信仰")
    private String religiousDiet;

    @Schema(description = "菜系偏好")
    private List<String> cuisinePrefs;

    @Schema(description = "辣度偏好")
    private Integer spicinessLevel;

    @Schema(description = "酸甜度偏好")
    private Integer sweetnessLevel;

    @Schema(description = "咸淡度偏好")
    private Integer saltinessLevel;

    @Schema(description = "挑食清单")
    private List<String> pickyEatingList;

    @Schema(description = "近期空腹血糖")
    private BigDecimal latestFbg;

    @Schema(description = "近期收缩压")
    private Integer latestSbp;

    @Schema(description = "近期舒张压")
    private Integer latestDbp;

    /**
     * 数据清洗：强制将所有有可能返回 null 的 JSON 数组列表初始化为空数组，防止前端报错
     */
    public void sanitizeNullLists() {
        if (healthGoals == null)
            healthGoals = Collections.emptyList();
        if (chronicDiseases == null)
            chronicDiseases = Collections.emptyList();
        if (allergens == null)
            allergens = Collections.emptyList();
        if (cuisinePrefs == null)
            cuisinePrefs = Collections.emptyList();
        if (pickyEatingList == null)
            pickyEatingList = Collections.emptyList();
    }
}
