package kz.iitu.springlab.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Individual variant #3: renders templates/access-denied.html with status 403. */
@Controller
public class AccessDeniedController {

    // no HTTP method on purpose: a forwarded POST (e.g. POST /books) must land here too
    @RequestMapping("/access-denied")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String accessDenied(HttpServletRequest request, Model model) {
        model.addAttribute("path", request.getAttribute("deniedPath"));
        model.addAttribute("reason", request.getAttribute("deniedReason"));
        return "access-denied";
    }
}
