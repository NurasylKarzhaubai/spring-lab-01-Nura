package kz.iitu.springlab.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    /**
     * Lab 12: the JSON API (/api/**) gets its own chain. Lab 11 (JWT) is not in this repository,
     * so the API uses HTTP Basic against the same database users. Credentials travel in a header,
     * no session cookie is created, so CSRF protection is not needed on this chain.
     * Lab 13: the actuator joins this chain (caches/metrics for ADMIN), sign-up is public,
     * and GET /api/slow is opened only when app.perf.public-slow=true (the perf profile).
     */
    @Bean
    @Order(1)
    SecurityFilterChain apiChain(HttpSecurity http,
                                 @Value("${app.perf.public-slow:false}") boolean publicSlow) throws Exception {
        http
            .securityMatcher("/api/**", "/actuator/**")
            .authorizeHttpRequests(auth -> {
                if (publicSlow) {
                    auth.requestMatchers(HttpMethod.GET, "/api/slow").permitAll();   // perf profile only
                }
                auth
                    .requestMatchers("/actuator/health").permitAll()
                    .requestMatchers("/actuator/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/signup").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("USER", "ADMIN")
                    .anyRequest().hasRole("ADMIN");          // POST, PUT, PATCH, DELETE
            })
            .httpBasic(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    /** Lab 10: the browser chain (login form, sessions, CSRF) is unchanged. */
    @Bean
    @Order(2)
    SecurityFilterChain filterChain(HttpSecurity http,
                                    CustomAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/login", "/css/**", "/error", "/access-denied").permitAll()
                .requestMatchers(HttpMethod.GET, "/books/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/books/**").hasRole("ADMIN")      // create, edit, delete
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .formLogin(form -> form.permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/?logout"))
            // variant 3: our own 403 page instead of the Whitelabel error page
            .exceptionHandling(ex -> ex.accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
