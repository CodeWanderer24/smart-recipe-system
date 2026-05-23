package com.chenxu.recipejavabackend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * C 端"我的家庭"聚合响应 VO
 * <p>
 * 与 Web 端的 {@link FamilyDetailVO} 不同之处：
 * <ul>
 * <li>成员列表用的是 {@link MemberProfileVO}（包含饮食画像），而非基础的 FamilyMember 实体。</li>
 * <li>FamilyDetailVO 返回的是"原始"成员数据，C 端需要更完整的画像信息。</li>
 * </ul>
 *
 * @author chenxu
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AppFamilyVO", description = "C端家庭信息（含成员完整画像列表）")
public class AppFamilyVO {

    @Schema(description = "家庭ID")
    private Long familyId;

    @Schema(description = "家庭名称")
    private String familyName;

    @Schema(description = "厨房硬件设施列表")
    private List<String> kitchenAppliances;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "家庭成员列表（含完整饮食画像）")
    private List<MemberProfileVO> members;
}
