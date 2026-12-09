package kz.iitu.springlab.jobs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Lab 13, task 3, variant 3: nightly overdue marking, cron 02:00 with an explicit zone.
 * The loans module (labs 7-9) is not in this repository, so the job marks nothing yet;
 * it shows the trigger, the zone and the sched- thread. The cron and zone are properties,
 * so the demo profile can fire it every 20 seconds without changing the code.
 */
@Component
public class OverdueMarkingJob {

    private static final Logger log = LoggerFactory.getLogger(OverdueMarkingJob.class);

    @Scheduled(cron = "${app.jobs.overdue-marking.cron}", zone = "${app.jobs.overdue-marking.zone}")
    void markOverdueLoans() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Almaty"));
        log.info("overdue marking for loans due before {}: 0 marked (no loans module yet) on {}",
                today, Thread.currentThread().getName());
    }
}
