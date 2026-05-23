package com.chenxu.recipejavabackend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MinIO 配置属性映射类
 * <p>
 * 将 application.yml 中 minio.* 前缀的配置自动绑定到此 Bean。
 * 使用 {@code @ConfigurationProperties} 而非 {@code @Value}，
 * 可以集中管理配置、便于类型安全和 IDE 补全。
 *
 * @author chenxu
 */
@Data
@Component
@ConfigurationProperties(prefix = "minio")
public class MinioProperties {

    /** MinIO 服务地址，例如 http://localhost */
    private String endpoint;

    /** MinIO API 端口，默认 9000 */
    private int port;

    /** Access Key（账号） */
    private String accessKey;

    /** Secret Key（密码） */
    private String secretKey;

    /** 默认存储桶名称 */
    private String bucketName;
}
