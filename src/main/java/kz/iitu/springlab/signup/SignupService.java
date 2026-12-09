package kz.iitu.springlab.signup;

import kz.iitu.springlab.security.AppUser;
import kz.iitu.springlab.security.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

/** Lab 13: stores the new member. Returns only the id - that is what goes to the async task. */
@Service
public class SignupService {

    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    public SignupService(AppUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public long register(SignupRequest request) {
        String username = request.username().trim();
        if (users.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username " + username + " is taken");
        }
        AppUser saved = users.save(new AppUser(username, encoder.encode(request.password()), Set.of("USER")));
        return saved.getId();
    }
}
