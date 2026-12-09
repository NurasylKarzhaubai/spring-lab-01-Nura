package kz.iitu.springlab.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Lab 13, task 2. @Async methods run on Spring Boot's applicationTaskExecutor:
 * threads named async-N, core 4, max 8, queue 50 (spring.task.execution in application.yml).
 */
@Configuration
@EnableAsync
public class AsyncConfig {
}
