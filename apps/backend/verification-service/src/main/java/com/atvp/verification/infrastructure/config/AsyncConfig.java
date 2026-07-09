package com.atvp.verification.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Dedicated thread pool for verification pipeline execution, kept separate
 * from Tomcat's request-handling threads so a burst of slow AI/evidence
 * calls can never starve the HTTP layer. Sized conservatively for Phase 2;
 * revisit alongside the HPA policy in docs/07-DEPLOYMENT-ARCHITECTURE.md
 * once real traffic data exists.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "verificationExecutor")
    public Executor verificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("verification-worker-");
        executor.initialize();
        return executor;
    }
}
