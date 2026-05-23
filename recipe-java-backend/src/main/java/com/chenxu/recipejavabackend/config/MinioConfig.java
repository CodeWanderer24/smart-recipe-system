package com.chenxu.recipejavabackend.config;

import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO Bean 配置类
 * <p>
 * 将 {@link MinioClient} 注册到 Spring 容器中，以便在整个项目中通过
 * 依赖注入使用，而无需手动创建客户端实例。
 *
 * @author chenxu
 */
@Configuration
@RequiredArgsConstructor
public class MinioConfig {

    private final MinioProperties minioProperties;

    /**
     * 创建并注册 MinioClient Bean。
     * <p>
     * endpoint 需要带上端口号才能正确连接，格式为 {@code http://host:port}。
     *
     * @return 已配置连接信息的 MinioClient
     */
    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(minioProperties.getEndpoint(), minioProperties.getPort(), false)
                .credentials(minioProperties.getAccessKey(), minioProperties.getSecretKey())
                .build();
    }
}
