package com.yunshu.zhixue.config;

import com.yunshu.zhixue.config.properties.StorageProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Web MVC 配置：本地开发时把 /uploads/** 映射到本地存储目录
 * （生产环境由 Nginx 直接托管上传目录静态资源）。
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final StorageProperties storageProperties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 仅本地磁盘存储模式由后端直接托管 /uploads/**；MinIO 模式由 Nginx 反向代理到 MinIO
        if (!"local".equalsIgnoreCase(storageProperties.getType())) {
            return;
        }
        Path root = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        String location = root.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler(storageProperties.getPublicPath() + "/**")
                .addResourceLocations(location);
    }
}
