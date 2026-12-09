# Lab 13 — evidence (variant 3)

Student: Karzhaubai Nurasyl, IT1-2411 IS. Branch `lab13`, created from `lab12`.

Variant 3: `AuthorService.byId` cached in Caffeine; welcome e-mail on sign-up with `@Async`;
nightly overdue marking with `cron 0 0 2 * * *`, zone `Asia/Almaty`; load test: delay 400 ms,
Tomcat pool 25, concurrency 200.

Machine: Windows 11, 20 logical processors (`$env:NUMBER_OF_PROCESSORS`), Java 21.0.12.1,
Spring Boot 4.1.1, oha 1.17.0. Every measured run: `oha -n 2000 -c 200 <url>` after a warm-up of
`oha -n 500 -c 50 <url>` that was discarded.

## Ceiling computed before the run (Little's law)

Throughput = concurrency in service / time per request.

- MVC, platform threads: 25 threads / 0.4 s = **62.5 requests per second**.
- MVC, virtual threads: the pool limit is gone, so oha's 200 connections limit it: 200 / 0.4 s = 500 req/s.
- WebFlux `/slow` (300 ms, `Mono.delay`): 200 / 0.3 s = 667 req/s.
- WebFlux `/blocking`: Reactor Netty has one event loop per processor, so 20 loops: 20 / 0.3 s = 66.7 req/s.
- WebFlux `/blocking-fixed`: boundedElastic allows 10 × 20 = 200 threads, the same as the concurrency: 200 / 0.3 s = 667 req/s.

## Results

| Configuration | Concurrency | req/s | p50, ms | p99, ms | Errors |
|---|---|---|---|---|---|
| MVC, platform threads (pool of 25), 400 ms | 200 | 61.4 | 3618 | 4069 | 0 |
| MVC, virtual threads, 400 ms | 200 | 457.4 | 421 | 501 | 0 |
| WebFlux, `Mono.delay`, 300 ms | 200 | 610.9 | 312 | 431 | 0 |
| WebFlux, `Thread.sleep` on the event loop, 300 ms | 200 | 64.1 | 3111 | 5615 | 0 |
| WebFlux, sleep on `boundedElastic`, 300 ms | 200 | 562.2 | 313 | 392 | 0 |

Threads seen in the response: `Thread[#83,http-nio-8080-exec-17,5,main]` with platform threads,
`VirtualThread[#2616,tomcat-handler-2523]/runnable@ForkJoinPool-1-worker-12` with virtual threads.

## What the numbers say

1. With 25 platform threads and 400 ms per request Little's law allows 62.5 req/s; we measured
   61.4 (98 %), and the p50 of 3.6 s is the queue: 200 clients share 25 threads, so each request waits
   about 200 / 25 = 8 rounds × 0.4 s ≈ 3.2 s before and during its own 0.4 s.
2. Virtual threads remove the pool as the limit: a sleeping virtual thread releases its carrier, so all
   200 connections are served at once, and the measurement (457 req/s, p50 421 ms) is 91 % of the
   200 / 0.4 = 500 ceiling; the rest is connection set-up and JSON work around the sleep.
3. `Mono.delay` holds no thread at all while it waits, so WebFlux reached 611 req/s of the 667 possible,
   with a p50 only 12 ms above the 300 ms delay.
4. `Thread.sleep` on the event loop collapsed it to 64 req/s against the predicted 20 / 0.3 = 66.7:
   each of the 20 Netty loops serves its 10 connections one after another, which is exactly the
   3.1 s p50 (10 × 0.3 s).
5. Moving the sleep to `boundedElastic` recovered 562 req/s, 92 % of the non-blocking figure, but not
   all of it: every request now costs a thread hop and a real blocked thread, and the pool is capped at
   10 × cores = 200 threads, so at a concurrency above 200 it would queue again while `Mono.delay` would not.

What surprised me: the boundedElastic fix came much closer to `Mono.delay` than I expected. The reason is
that on 20 processors its cap (200 threads) equals the test's concurrency, so in this test the cap was
never reached; on a 4-core laptop (cap 40) the same run would give about 40 / 0.3 ≈ 133 req/s.

## Which one for the catalogue

Virtual threads. The catalogue is Spring MVC with blocking JPA/JDBC, Spring Security filters and Thymeleaf;
one property gives most of WebFlux's gain for waiting without rewriting any of it. WebFlux would need R2DBC
instead of JPA, reactive security and a rewrite of every service, and a single blocking call left anywhere
reproduces the `/blocking` collapse. With a real database behind `/api/slow`, the limit would move from
threads to the HikariCP connection pool (10 connections by default), so that pool would be the next thing to size.

## Other evidence (screenshots in the report)

- Cache: first `GET /api/authors/1` logs `select … from author`, the second logs none; after `PUT` the
  next GET selects again; `/actuator/caches` shows the `authors` Caffeine cache; `cache.gets` = 4.
- `@Async`: `POST /api/signup` answered in 0.098 s, the e-mail ran on `async-1`;
  `POST /api/signup?mode=self` took 2.07 s, everything on `http-nio-8080-exec-9` (self-invocation).
- `@Scheduled`: with the `demo` profile the job logs every 20 s on `sched-1`; the real schedule is
  `0 0 2 * * *` in `Asia/Almaty`.
- `/api/slow` exists only in the `perf` profile and is permitted only when `app.perf.public-slow=true`,
  so the merged default configuration does not expose it.
