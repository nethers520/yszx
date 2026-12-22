package com.yunshu.zhixue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 云枢智学后端启动类（模块化单体）。
 *
 * <p>业务模块 Mapper 统一使用 {@code @Mapper} 注解，由 MyBatis-Plus Starter 自动扫描，
 * 无需额外 {@code @MapperScan}。</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class YunshuZhixueApplication {

    public static void main(String[] args) {
        SpringApplication.run(YunshuZhixueApplication.class, args);
    }
}
