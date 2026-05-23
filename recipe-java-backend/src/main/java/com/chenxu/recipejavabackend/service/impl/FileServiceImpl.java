package com.chenxu.recipejavabackend.service.impl;

import com.chenxu.recipejavabackend.common.MinioUtil;
import com.chenxu.recipejavabackend.exception.BusinessException;
import com.chenxu.recipejavabackend.service.IFileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件存储业务层实现类
 * <p>
 * 实现 {@link IFileService} 接口，封装文件上传的所有业务规则：
 * <ol>
 * <li><b>非空校验</b>：文件不能为 null 或空</li>
 * <li><b>类型校验</b>：仅接受图片类型（image/*）</li>
 * <li><b>大小限制</b>：单文件不超过 10MB</li>
 * <li><b>委托上传</b>：通过 {@link MinioUtil} 完成实际的对象存储写入</li>
 * </ol>
 * Controller 层无需关心任何校验细节，所有业务规则在此集中管理。
 *
 * @author chenxu
 * @see IFileService
 * @see MinioUtil
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements IFileService {

    /** MinIO 底层工具，负责实际的文件 I/O 操作 */
    private final MinioUtil minioUtil;

    /**
     * {@inheritDoc}
     * <p>
     * 业务校验逻辑：
     * <ul>
     * <li>文件为空 → 抛出 {@link BusinessException}（code: 400）</li>
     * <li>非图片类型 → 抛出 {@link BusinessException}（code: 400）</li>
     * <li>超过 10MB → 抛出 {@link BusinessException}（code: 400）</li>
     * <li>MinIO 传输故障 → 抛出 {@link RuntimeException}，全局处理器返回 500</li>
     * </ul>
     *
     * @param file 前端上传的文件对象
     * @return 文件的完整访问 URL
     */
    @Override
    public String upload(MultipartFile file) {
        // 1. 非空校验
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "上传文件不能为空");
        }

        // 2. 文件类型校验（仅允许图片格式）
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException(400, "仅支持上传图片文件（jpg / png / gif / webp 等）");
        }

        // 3. 文件大小校验（上限 10MB）
        long maxSizeBytes = 10L * 1024 * 1024; // 10 MB
        if (file.getSize() > maxSizeBytes) {
            throw new BusinessException(400, "文件大小不能超过 10MB，当前文件：" + (file.getSize() / 1024 / 1024) + "MB");
        }

        log.info("[FileService] 开始上传，文件名：{}，类型：{}，大小：{} KB",
                file.getOriginalFilename(), contentType, file.getSize() / 1024);

        // 4. 交由 MinioUtil 执行实际上传，返回访问 URL
        String fileUrl = minioUtil.uploadFile(file);

        log.info("[FileService] 上传完成，访问 URL：{}", fileUrl);
        return fileUrl;
    }
}
