package com.mdtl.appforge.integration.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Webhook deliveries (with their retries) run on a bounded pool so a slow target never blocks the API. */
@Configuration
@EnableAsync
public class AsyncConfig {

    public static final String WEBHOOK_EXECUTOR = "webhookExecutor";

    @Bean(name = WEBHOOK_EXECUTOR)
    ThreadPoolTaskExecutor webhookExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("webhook-");
        executor.initialize();
        return executor;
    }
}
