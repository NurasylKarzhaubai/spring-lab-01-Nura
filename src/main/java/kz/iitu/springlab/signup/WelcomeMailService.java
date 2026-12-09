package kz.iitu.springlab.signup;

import kz.iitu.springlab.security.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Lab 13, task 2, variant 3: the welcome e-mail on sign-up.
 * The method takes the user's id, not the AppUser entity: it runs on another thread,
 * outside the caller's transaction, so it loads what it needs itself.
 */
@Service
public class WelcomeMailService {

    private static final Logger log = LoggerFactory.getLogger(WelcomeMailService.class);

    private final AppUserRepository users;

    public WelcomeMailService(AppUserRepository users) {
        this.users = users;
    }

    @Async
    public CompletableFuture<Void> sendWelcome(long userId) {
        String username = users.findById(userId).map(u -> u.getUsername()).orElse("?");
        log.info("sending welcome e-mail to {} (user {}) on {}", username, userId, Thread.currentThread().getName());
        sleep(Duration.ofSeconds(2));                       // stands in for a mail server
        log.info("welcome e-mail to {} sent on {}", username, Thread.currentThread().getName());
        return CompletableFuture.completedFuture(null);
    }

    /**
     * The mistake, kept on purpose for the defence: this.sendWelcome(...) is a plain Java call
     * inside the same object, so it never passes through the Spring proxy and @Async is ignored.
     * The two-second sleep runs on the request thread.
     */
    public void sendWelcomeViaSelfInvocation(long userId) {
        log.info("self-invocation: calling sendWelcome directly on {}", Thread.currentThread().getName());
        sendWelcome(userId);
    }

    private static void sleep(Duration d) {
        try {
            Thread.sleep(d);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
