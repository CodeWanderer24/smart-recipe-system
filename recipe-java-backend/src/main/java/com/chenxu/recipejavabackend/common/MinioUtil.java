package com.chenxu.recipejavabackend.common;

import com.chenxu.recipejavabackend.config.MinioProperties;
import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * MinIO 文件操作工具类
 * <p>
 * 封装与 MinIO 的常用交互操作，包括：
 * <ul>
 * <li>上传文件并返回可访问 URL</li>
 * <li>删除文件</li>
 * <li>生成预签名临时访问链接</li>
 * </ul>
 * 该类注册为 Spring Bean，统一管理 MinIO 操作，避免在 Controller / Service
 * 中直接调用 MinioClient，保证代码整洁。
 *
 * @author chenxu
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MinioUtil {

    private final MinioClient minioClient;
    private final MinioProperties minioProperties;

    /**
     * 上传文件到 MinIO，并返回文件的永久访问 URL。
     * <p>
     * 文件命名策略：UUID + 原始扩展名，彻底杜绝重名覆盖问题。
     *
     * @param file 前端上传的 MultipartFile
     * @return 文件的完整访问 URL，格式：http://host:port/bucketName/objectName
     * @throws RuntimeException 上传失败时抛出，由全局异常处理器统一处理
     */
    public String uploadFile(MultipartFile file) {
        try {
            // 1. 提取原始文件名的扩展名，例如 ".jpg"
            String originalFilename = file.getOriginalFilename();
            String suffix = (originalFilename != null && originalFilename.contains("."))
                    ? originalFilename.substring(originalFilename.lastIndexOf("."))
                    : "";

            // 2. 生成全局唯一文件名，防止同名文件相互覆盖
            String objectName = UUID.randomUUID().toString().replace("-", "") + suffix;

            // 3. 执行上传
            try (InputStream inputStream = file.getInputStream()) {
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(minioProperties.getBucketName())
                                .object(objectName)
                                .stream(inputStream, file.getSize(), -1)
                                .contentType(file.getContentType())
                                .build());
            }

            // 4. 拼接并返回访问 URL
            String url = minioProperties.getEndpoint() + ":"
                    + minioProperties.getPort() + "/"
                    + minioProperties.getBucketName() + "/"
                    + objectName;

            log.info("[MinIO] 文件上传成功，URL: {}", url);
            return url;

        } catch (Exception e) {
            log.error("[MinIO] 文件上传失败", e);
            throw new RuntimeException("文件上传到 MinIO 失败：" + e.getMessage());
        }
    }

    /**
     * 从 MinIO 删除指定文件。
     *
     * @param objectName 文件的 Object 名称（不含桶名前缀）
     */
    public void deleteFile(String objectName) {
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .object(objectName)
                            .build());
            log.info("[MinIO] 文件删除成功：{}", objectName);
        } catch (Exception e) {
            log.error("[MinIO] 文件删除失败：{}", objectName, e);
            throw new RuntimeException("文件从 MinIO 删除失败：" + e.getMessage());
        }
    }

    /**
     * 生成预签名的临时访问 URL（适用于私有桶）。
     * <p>
     * 如果桶策略为 {@code public}，则直接使用 {@link #uploadFile} 返回的 URL 即可，
     * 无需调用此方法。
     *
     * @param objectName 文件的 Object 名称
     * @param expiry     URL 有效期（分钟）
     * @return 临时访问 URL
     */
    public String getPresignedUrl(String objectName, int expiry) {
        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .object(objectName)
                            .method(Method.GET)
                            .expiry(expiry, TimeUnit.MINUTES)
                            .build());
        } catch (Exception e) {
            log.error("[MinIO] 生成预签名 URL 失败：{}", objectName, e);
            throw new RuntimeException("生成预签名 URL 失败：" + e.getMessage());
        }
    }
}
