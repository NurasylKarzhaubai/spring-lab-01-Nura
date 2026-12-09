package kz.iitu.springlab.perf;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

/**
 * Lab 13, task 4, variant 3: an endpoint that only waits (400 ms), so the load test measures threads
 * and nothing else. It exists only in the perf profile, and only that profile opens it in the API chain.
 */
@RestController
@Profile("perf")
public class SlowController {

    private final Duration delay;

    public SlowController(@Value("${app.perf.slow-delay:400ms}") Duration delay) {
        this.delay = delay;
    }

    @GetMapping("/api/slow")
    public Map<String, Object> slow() throws InterruptedException {
        Thread.sleep(delay);
        return Map.of("ok", true, "thread", Thread.currentThread().toString());
    }
}
