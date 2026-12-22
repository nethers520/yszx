package com.yunshu.zhixue.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步任务线程池配置（AI 面试评分异步化）。
 *
 * <p>Bean 名称 {@code aiScoringExecutor}，使用方式：{@code @Async("aiScoringExecutor")}。</p>
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    public static final String AI_SCORING_EXECUTOR = "aiScoringExecutor";

    @Bean(name = AI_SCORING_EXECUTOR)
    public ThreadPoolTaskExecutor aiScoringExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("ai-scoring-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
