package bi.lv.pv.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.WebAttributes;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.ModelAndView;

@Controller
public class LoginController {

    @Autowired
    MessageSource messageSource;

    @Autowired
    LocaleResolver localeResolver;

    @GetMapping("/login-error")
    public ModelAndView loginError(HttpServletRequest request, ModelAndView model){
        HttpSession session = request.getSession(false);
        String errorMessage = null;

        if (session != null){
            AuthenticationException ex = (AuthenticationException)session.getAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
            if (ex instanceof InternalAuthenticationServiceException)
                errorMessage = ex.getMessage();
            else if (ex instanceof BadCredentialsException)
                errorMessage = messageSource.getMessage("login.badCredentials", null, localeResolver.resolveLocale(request));
            else
                errorMessage = ex.getMessage();
        }


        model.addObject("errorMessage", errorMessage);
        model.setViewName("login");

        return model;
    }

    @GetMapping("/login")
    public ModelAndView login(HttpServletRequest request, ModelAndView model){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        model.setViewName(!(auth instanceof AnonymousAuthenticationToken) ? "redirect:/" : "login");
        return model;
    }
}
