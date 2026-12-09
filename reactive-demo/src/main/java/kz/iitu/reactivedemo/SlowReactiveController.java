package kz.iitu.reactivedemo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Map;

/**
 * Lab 13, task 5. The same 300 ms wait three ways:
 *   /slow            Mono.delay - a timer, no thread waits
 *   /blocking        Thread.sleep on the event loop - the mistake
 *   /blocking-fixed  the same sleep moved to boundedElastic
 */
@RestController
class SlowReactiveController {

    private static final long DELAY_MS = 300;

    @GetMapping("/slow")
    Mono<Map<String, Object>> slow() {
        return Mono.delay(Duration.ofMillis(DELAY_MS))                  // no thread waits
                .map(t -> Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    @GetMapping("/blocking")                                            // the mistake
    Mono<Map<String, Object>> blocking() throws InterruptedException {
        Thread.sleep(DELAY_MS);                                         // blocks the event loop
        return Mono.just(Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    @GetMapping("/blocking-fixed")
    Mono<Map<String, Object>> blockingFixed() {
        return Mono.fromCallable(() -> {
                    Thread.sleep(DELAY_MS);                             // still blocking, but not on the event loop
                    return Map.<String, Object>of("ok", true, "thread", Thread.currentThread().getName());
                })
                .subscribeOn(Schedulers.boundedElastic());
    }
}
