package kz.iitu.springlab.signup;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Lab 13, task 2. POST /api/signup           -> e-mail sent by the async proxy (fast response)
 *                 POST /api/signup?mode=self -> self-invocation, @Async bypassed (about 2 s)
 */
@RestController
@RequestMapping("/api/signup")
public class SignupController {

    private static final Logger log = LoggerFactory.getLogger(SignupController.class);

    private final SignupService signup;
    private final WelcomeMailService welcomeMail;

    public SignupController(SignupService signup, WelcomeMailService welcomeMail) {
        this.signup = signup;
        this.welcomeMail = welcomeMail;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> signUp(@Valid @RequestBody SignupRequest request,
                                      @RequestParam(defaultValue = "async") String mode) {
        long userId = signup.register(request);             // committed before the e-mail starts
        log.info("sign-up of user {} handled on {}", userId, Thread.currentThread().getName());
        if ("self".equals(mode)) {
            welcomeMail.sendWelcomeViaSelfInvocation(userId);
        } else {
            welcomeMail.sendWelcome(userId);
        }
        return Map.of("id", userId, "username", request.username(), "mode", mode);
    }
}
