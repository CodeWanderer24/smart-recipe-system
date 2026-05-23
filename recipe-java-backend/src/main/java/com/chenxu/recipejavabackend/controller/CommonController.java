package com.chenxu.recipejavabackend.controller;

import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.service.IFileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 公共接口控制器
 * <p>
 * 提供与具体业务模块无关的通用接口，当前包含文件上传功能。
 * <p>
 * <b>设计原则</b>：Controller 层仅负责：
 * <ol>
 * <li>接收 HTTP 请求参数</li>
 * <li>调用 Service 层方法（不含任何业务逻辑）</li>
 * <li>将 Service 返回值封装为统一响应体 {@link Result} 并返回</li>
 * </ol>
 * 所有业务校验（文件大小、类型等）均在
 * {@link com.chenxu.recipejavabackend.service.impl.FileServiceImpl} 中处理。
 *
 * @author chenxu
 */
@Slf4j
@Tag(name = "公共接口", description = "文件上传等通用功能")
@RestController
@RequestMapping("/common")
@RequiredArgsConstructor
public class CommonController {

    /**
     * 构造器注入文件服务接口。
     * 依赖抽象接口而非具体实现，满足开闭原则。
     */
    private final IFileService fileService;

    /**
     * 文件上传接口
     * <p>
     * 接收前端传来的文件，委托 {@link IFileService} 执行校验和上传，
     * 返回文件在 MinIO 中的可访问 URL。
     * <p>
     * 前端使用 URL 流程：
     * 
     * <pre>
     * 1. 调用此接口上传图片 → 获得 imageUrl
     * 2. 提交表单时，将 imageUrl 填入对应字段（如：dish.imageUrl）
     * 3. 数据库仅存储 URL 字符串，不存储图片二进制数据
     * </pre>
     *
     * @param file 前端 multipart/form-data 表单中的 file 字段
     * @return 统一响应体，data 字段为文件完整访问 URL
     */
    @Operation(summary = "上传文件", description = "将图片上传至 MinIO 对象存储，返回可直接访问的文件 URL")
    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        // Controller 层：只调用 Service，不做任何业务判断
        String fileUrl = fileService.upload(file);
        return Result.success("上传成功", fileUrl);
    }
}
