package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 成员饮食画像与病理表（核心算法依据）
 * 定位：一对一绑定 family_member，将所有复杂的"目标、病理、忌口、口味"全部具象化
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "member_dietary_profile", autoResultMap = true)
@Schema(name = "MemberDietaryProfile", description = "成员饮食画像与病理表")
public class MemberDietaryProfile implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 成员ID（主键 & 外键，与 family_member.id 一对一绑定）
     */
    @Schema(description = "关联的成员ID（一对一主键）")
    @TableId(value = "member_id", type = IdType.INPUT)
    private Long memberId;

    /**
     * 【必填】核心健康目标（多选 JSON 数组）
     * 可选值：FAT_LOSS(减脂), MUSCLE(增肌), MAINTAIN(维持), LOWER_BP(降压), SUGAR_CTRL(控糖)
     */
    @Schema(description = "核心健康目标（多选），如：[\"FAT_LOSS\", \"MUSCLE\"]")
    @TableField(value = "health_goals", typeHandler = JacksonTypeHandler.class)
    private List<String> healthGoals;

    /**
     * 【选填】慢性病与代谢异常史（多选 JSON 数组）
     * 可选值：DIABETES_2(二型糖尿病), HYPERTENSION(高血压), HYPERLIPIDEMIA(高血脂),
     * GOUT(痛风), FATTY_LIVER(脂肪肝), ULCER(胃肠道溃疡)
     */
    @Schema(description = "慢性病史（多选），如：[\"HYPERTENSION\", \"GOUT\"]")
    @TableField(value = "chronic_diseases", typeHandler = JacksonTypeHandler.class)
    private List<String> chronicDiseases;

    /**
     * 【绝对红线】过敏原（多选 JSON 数组，算法一票否决）
     * 可选值：PEANUT(花生), SEAFOOD(海鲜), LACTOSE(乳糖), SOY(大豆), GLUTEN(麸质)
     */
    @Schema(description = "过敏原（多选，绝对禁忌），如：[\"PEANUT\", \"SEAFOOD\"]")
    @TableField(value = "allergens", typeHandler = JacksonTypeHandler.class)
    private List<String> allergens;

    /**
     * 【绝对红线】宗教/饮食信仰（单选）
     * 可选值：NONE(无), HALAL(清真), VEGAN(纯素食), OVO_LACTO(蛋奶素)
     */
    @Schema(description = "宗教/饮食信仰（单选），如：HALAL")
    @TableField("religious_diet")
    private String religiousDiet;

    /**
     * 【亮点】地域与菜系偏好（多选 JSON 数组）
     * 可选值：SICHUAN(川湘麻辣), ZHEJIANG(江浙清淡), CANTONESE(粤菜原味),
     * NORTHERN(北方咸鲜), WESTERN(西式简餐)
     */
    @Schema(description = "菜系偏好（多选），如：[\"SICHUAN\", \"CANTONESE\"]")
    @TableField(value = "cuisine_prefs", typeHandler = JacksonTypeHandler.class)
    private List<String> cuisinePrefs;

    /**
     * 【必填】辣度偏好（口味滑块）：0=不吃辣，1=微辣，2=中辣，3=重辣
     */
    @Schema(description = "辣度偏好（0:不辣 ~ 3:重辣）")
    @TableField("spiciness_level")
    private Integer spicinessLevel;

    /**
     * 【必填】酸甜度偏好（口味滑块）：1(极淡) ~ 5(重甜)
     */
    @Schema(description = "酸甜度偏好（1:极淡 ~ 5:重甜）")
    @TableField("sweetness_level")
    private Integer sweetnessLevel;

    /**
     * 【必填】咸淡度偏好（口味滑块）：1(清淡) ~ 5(重口)
     */
    @Schema(description = "咸淡度偏好（1:清淡 ~ 5:重口）")
    @TableField("saltiness_level")
    private Integer saltinessLevel;

    /**
     * 【人性化】挑食清单（直接存文本数组，不过敏但不想吃的食物）
     * 示例：["香菜", "大蒜", "葱", "苦瓜", "折耳根"]
     */
    @Schema(description = "挑食清单（不过敏但不想吃），如：[\"香菜\", \"葱\"]")
    @TableField(value = "picky_eating_list", typeHandler = JacksonTypeHandler.class)
    private List<String> pickyEatingList;

    /**
     * 【高阶功能】近期空腹血糖值（mmol/L），如：6.5
     * 用于判断血糖控制情况，辅助糖尿病患者的饮食调整
     */
    @Schema(description = "近期空腹血糖（mmol/L），如：6.5")
    @TableField("latest_fbg")
    private BigDecimal latestFbg;

    /**
     * 【高阶功能】近期收缩压（高压，mmHg），如：135
     */
    @Schema(description = "近期收缩压/高压（mmHg），如：135")
    @TableField("latest_sbp")
    private Integer latestSbp;

    /**
     * 【高阶功能】近期舒张压（低压，mmHg），如：85
     */
    @Schema(description = "近期舒张压/低压（mmHg），如：85")
    @TableField("latest_dbp")
    private Integer latestDbp;

    /**
     * 偏好画像最后修改时间（自动填充）
     */
    @Schema(description = "最后更新时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
