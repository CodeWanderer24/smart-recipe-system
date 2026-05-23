package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 家庭成员超大聚合保存 DTO
 * <p>
 * 包含了生理基础表 (family_member) 和 饮食画像表 (member_dietary_profile) 的所有字段。
 *
 * @author chenxu
 */
@Data
@Schema(name = "MemberSaveDTO", description = "家庭成员及饮食画像聚合保存参数")
public class MemberSaveDTO {

    // ==========================================
    // 基础生理信息 (family_member)
    // ==========================================

    @Schema(description = "成员ID(新增时不传，修改时必传)")
    private Long id;

    @Schema(description = "所属家庭ID(必传)")
    private Long familyId;

    @Schema(description = "关联的系统用户ID(选传)")
    private Long userId;

    @NotBlank(message = "成员称呼不能为空")
    @Schema(description = "成员称呼")
    private String roleName;

    @Schema(description = "性别（1:男，0:女）")
    private Integer gender;

    @Schema(description = "出生日期")
    private LocalDate birthDate;

    @DecimalMin(value = "0.0", message = "身高不能为负数")
    @Schema(description = "身高（cm）")
    private BigDecimal height;

    @DecimalMin(value = "0.0", message = "体重不能为负数")
    @Schema(description = "体重（kg）")
    private BigDecimal weight;

    @Schema(description = "日常活动强度（1:极轻，2:轻度，3:中度，4:重度）")
    @Min(value = 1)
    @Max(value = 4)
    private Integer activityLevel;

    @Schema(description = "特殊生理阶段（0:无，1:孕期，2:哺乳期，3:青少年发育期）")
    private Integer specialStage;

    // ==========================================
    // 复杂饮食画像与病理 (member_dietary_profile)
    // ==========================================

    @Schema(description = "核心健康目标（多选），如：[\"FAT_LOSS\", \"MUSCLE\"]")
    private List<String> healthGoals;

    @Schema(description = "慢性病史（多选），如：[\"HYPERTENSION\", \"GOUT\"]")
    private List<String> chronicDiseases;

    @Schema(description = "过敏原（多选，绝对禁忌），如：[\"PEANUT\", \"SEAFOOD\"]")
    private List<String> allergens;

    @Schema(description = "宗教/饮食信仰（单选），如：HALAL")
    private String religiousDiet;

    @Schema(description = "菜系偏好（多选），如：[\"SICHUAN\", \"CANTONESE\"]")
    private List<String> cuisinePrefs;

    @Schema(description = "辣度偏好（0:不辣 ~ 3:重辣）")
    @Min(value = 0)
    @Max(value = 3)
    private Integer spicinessLevel;

    @Schema(description = "酸甜度偏好（1:极淡 ~ 5:重甜）")
    @Min(value = 1)
    @Max(value = 5)
    private Integer sweetnessLevel;

    @Schema(description = "咸淡度偏好（1:清淡 ~ 5:重口）")
    @Min(value = 1)
    @Max(value = 5)
    private Integer saltinessLevel;

    @Schema(description = "挑食清单（不过敏但不想吃），如：[\"香菜\", \"葱\"]")
    private List<String> pickyEatingList;

    @Schema(description = "近期空腹血糖（mmol/L），如：6.5")
    private BigDecimal latestFbg;

    @Schema(description = "近期收缩压/高压（mmHg），如：135")
    private Integer latestSbp;

    @Schema(description = "近期舒张压/低压（mmHg），如：85")
    private Integer latestDbp;
}
