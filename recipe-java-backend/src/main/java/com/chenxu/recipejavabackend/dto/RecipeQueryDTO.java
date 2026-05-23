package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 食谱分页查询条件封装 DTO
 * <p>
 * 将分页参数与多个查询维度统一封装，Controller 层以 GET Query Param 方式接收，
 * 所有字段均为可选，不传则忽略（动态 SQL 仅在字段非空时追加对应条件）。
 * <p>
 * <b>支持的查询维度：</b>
 * <ul>
 * <li>菜名模糊搜索（keyword）</li>
 * <li>菜系精确匹配（cuisineType）</li>
 * <li>烹饪难度（difficulty：1=简单 2=中等 3=困难）</li>
 * <li>最大辣度（maxSpicinessLevel：用户能接受的最高辣度）</li>
 * <li>最长烹饪时长（maxPrepTime：分钟，方便筛"快手菜"）</li>
 * <li>热量范围（minKcal / maxKcal：减脂/增肌场景）</li>
 * <li>健康标记：是否高钠（isHighSodium）/ 是否高GI（isHighGi）</li>
 * <li>所需厨房硬件（reqAppliance：OVEN / AIR_FRYER / null=无特殊需求）</li>
 * </ul>
 *
 * @author chenxu
 */
@Data
@Schema(name = "RecipeQueryDTO", description = "食谱多维度分页查询条件")
public class RecipeQueryDTO {

    // =================== 分页参数 ===================

    /**
     * 当前页码，默认 1
     */
    @Schema(description = "当前页码", defaultValue = "1", example = "1")
    private int pageNo = 1;

    /**
     * 每页条数，默认 10
     */
    @Schema(description = "每页条数", defaultValue = "10", example = "10")
    private int pageSize = 10;

    // =================== 查询维度 ===================

    /**
     * 菜名关键字（LIKE 模糊搜索，可选）
     * 例：传入 "番茄" 可匹配 "番茄炒蛋"
     */
    @Schema(description = "菜名关键字（LIKE 模糊搜索）", example = "番茄")
    private String keyword;

    /**
     * 菜系类型，精确匹配（可选）
     * 可选值：SICHUAN / CANTONESE / ZHEJIANG / NORTHERN / WESTERN
     */
    @Schema(description = "菜系类型（精确匹配）", example = "SICHUAN")
    private String cuisineType;

    /**
     * 烹饪难度（精确匹配，可选）
     * 1 = 简单，2 = 中等，3 = 困难
     */
    @Schema(description = "烹饪难度（1=简单，2=中等，3=困难）", example = "1")
    private Integer difficulty;

    /**
     * 最大辣度（小于等于过滤，可选）
     * <p>
     * 取值范围：0~3（0=不辣，1=微辣，2=中辣，3=重辣）
     * 例：传入 1 则只返回辣度 ≤ 1 的食谱（不辣或微辣），适合不能吃辣的用户
     */
    @Schema(description = "最大辣度（0~3，≤过滤），如传1则查不辣+微辣", example = "1")
    private Integer maxSpicinessLevel;

    /**
     * 最长烹饪时间（分钟，小于等于过滤，可选）
     * 例：传入 30 则筛出 30 分钟内可完成的"快手菜"
     */
    @Schema(description = "最长烹饪时间（分钟，≤过滤），如传30则查快手菜", example = "30")
    private Integer maxPrepTime;

    /**
     * 总热量下限（kcal，可选）
     * 传入 300 则筛出热量 ≥ 300 kcal 的食谱（增肌/高热量需求）
     */
    @Schema(description = "热量下限（kcal，≥过滤）", example = "300")
    private Integer minKcal;

    /**
     * 总热量上限（kcal，可选）
     * 传入 500 则筛出热量 ≤ 500 kcal 的食谱（减脂场景）
     */
    @Schema(description = "热量上限（kcal，≤过滤）", example = "500")
    private Integer maxKcal;

    /**
     * 是否高钠（0=否，1=是，精确匹配，可选）
     * <p>
     * 高血压患者传入 0，只查低钠食谱；
     * 传入 1 则查高钠食谱。
     * 不传则不过滤。
     */
    @Schema(description = "高钠标记（0=否，1=是），高血压患者传0过滤高钠食谱", example = "0")
    private Integer isHighSodium;

    /**
     * 是否高GI（0=否，1=是，精确匹配，可选）
     * <p>
     * 糖尿病患者传入 0，只查低GI食谱；
     * 传入 1 则查高GI食谱。
     * 不传则不过滤。
     */
    @Schema(description = "高GI标记（0=否，1=是），糖尿病患者传0过滤高GI食谱", example = "0")
    private Integer isHighGi;

    /**
     * 所需厨房硬件（精确匹配，可选）
     * <p>
     * 传入具体值（如 OVEN）则只查需要该设备的食谱；
     * 传入 "NONE" 则查无特殊设备要求（req_appliance IS NULL）的食谱。
     * 不传则不过滤。
     */
    @Schema(description = "所需厨具（OVEN/AIR_FRYER/MICROWAVE/NONE=无特殊要求）", example = "OVEN")
    private String reqAppliance;
}
