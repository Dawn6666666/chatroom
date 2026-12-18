package com.example.demo.config;

import io.minio.MinioClient;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * MinIO 对象存储配置属性：绑定 yt.minio.* 配置并创建 MinioClient Bean。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "yt.minio")
public class MinioProperties {
    // 下载链接也会使用这个地址，运行前端的浏览器需要能访问它。
    private String endpointUrl;
    private String accessKey;
    private String secreKey;
    private String bucketName;
    private Integer previewExpiry; // 预览链接有效期，单位为小时

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder().endpoint(endpointUrl).credentials(accessKey, secreKey).build();
    }
}
