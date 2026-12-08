package kz.iitu.springlab.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Individual variant #3: a custom access-denied page.
 * Called by ExceptionTranslationFilter when an AUTHENTICATED user lacks the role
 * (and by CsrfFilter when the CSRF token is missing or wrong).
 * Instead of the default Whitelabel page it forwards to our own 403 template.
 */
@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(CustomAccessDeniedHandler.class);

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException, ServletException {
        String user = request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : "anonymous";
        log.warn("ACCESS DENIED: user={} {} {} reason={}",
                user, request.getMethod(), request.getRequestURI(), ex.getClass().getSimpleName());

        request.setAttribute("deniedPath", request.getMethod() + " " + request.getRequestURI());
        request.setAttribute("deniedReason", ex.getClass().getSimpleName() + ": " + ex.getMessage());
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/access-denied").forward(request, response);
    }
}
