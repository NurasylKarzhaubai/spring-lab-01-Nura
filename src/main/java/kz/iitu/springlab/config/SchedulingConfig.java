package kz.iitu.springlab.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Lab 13, task 3. Scheduled jobs run on threads named sched-N. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
