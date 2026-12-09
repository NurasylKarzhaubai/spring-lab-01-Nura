package kz.iitu.springlab.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Lab 13, task 1. The cache store is Caffeine; its size and TTL come from
 * spring.cache.caffeine.spec in application.yml (maximumSize=500, expireAfterWrite=10m).
 */
@Configuration
@EnableCaching
public class CacheConfig {
}
