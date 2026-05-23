package com.chenxu.recipejavabackend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * C端用户分页查询 DTO
 *
 * @author chenxu
 */
@Data
@Schema(name = "SysUserQueryDTO", description = "C端用户列表查询条件")
public class SysUserQueryDTO {

    @Schema(description = "当前页码", example = "1")
    private Integer pageNo = 1;

    @Schema(description = "每页数量", example = "10")
    private Integer pageSize = 10;

    @Schema(description = "昵称（模糊搜索）", example = "张三")
    private String nickname;

    @Schema(description = "手机号（精确搜索）", example = "13800138000")
    private String phone;
}
