package com.chenxu.recipejavabackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 积分与健康徽章表（系统的"游戏机"）
 * 定位：通过积分和勋章（Gamification）增加系统的粘性，解决用户坚持不下去的人性弱点
 *
 * @author chenxu
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "user_points_badge", autoResultMap = true)
@Schema(name = "UserPointsBadge", description = "积分与健康徽章表")
public class UserPointsBadge implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 记录唯一ID（雪花算法）
     */
    @Schema(description = "记录ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID（外键 -> sys_user.id，加索引）
     */
    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    /**
     * 当前积分余额（打卡+10分，评价+5分，未来可兑换虚拟头像框等）
     */
    @Schema(description = "当前积分余额")
    @TableField("points_balance")
    private Integer pointsBalance;

    /**
     * 获得的勋章列表（JSON 数组，设计亮点）
     * 格式：[{"name":"全勤宝宝","icon":"url","date":"2024-10-01"},{"name":"减脂达人","icon":"url"}]
     */
    @Schema(description = "获得的勋章列表（JSON），如：[{\"name\":\"全勤宝宝\",\"icon\":\"url\",\"date\":\"2024-10-01\"}]")
    @TableField(value = "badges_json", typeHandler = JacksonTypeHandler.class)
    private List<Object> badgesJson;

    /**
     * 最后签到日期（用于判断是否"连续打卡"，连续打卡增加奖励倍数）
     */
    @Schema(description = "最后签到日期（用于连续打卡判断）")
    @TableField("last_checkin_date")
    private LocalDate lastCheckinDate;

    /**
     * 更新时间（自动填充）
     */
    @Schema(description = "更新时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
