package bi.lv.pv.controller;

import bi.lv.pv.model.User;
import bi.lv.pv.service.MailSenderService;
import bi.lv.pv.service.UserService;
import bi.lv.pv.utils.Utils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.data.repository.query.Param;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.ModelAndView;

import java.util.Optional;

@Controller
public class ForgotPasswordController {

    @Autowired
    private UserService userService;

    @Autowired
    private MailSenderService mailSenderService;

    @Autowired
    MessageSource messageSource;

    @Autowired
    LocaleResolver localeResolver;

    @GetMapping("/forgot-password")
    public ModelAndView showForgotPasswordForm(ModelAndView model) {
        model.setViewName("password/forgot-password");
        model.addObject("notSent", true);
        return model;
    }

    @PostMapping("/forgot-password")
    public ModelAndView processForgotPassword(HttpServletRequest request, ModelAndView model) {
        final String userName = request.getParameter("username");
        model.setViewName("password/forgot-password");

        try {
            final String token = userService.resetPassword(userName);
            if (!StringUtils.hasLength(token))
                throw new Exception("Failed to generate reset token");

            String resetPasswordLink = Utils.getSiteURL(request) + "/reset-password?token=" + token;
            mailSenderService.sendPasswordRecoveryMessage(userName, resetPasswordLink);
            model.addObject("message", messageSource.getMessage("password.recovery.send.success", null, localeResolver.resolveLocale(request)));
            model.addObject("notSent", false);
        }catch (final UsernameNotFoundException e){
            model.addObject("error", messageSource.getMessage("password.recovery.userNotFound", null, localeResolver.resolveLocale(request)));
            model.addObject("notSent", true);
        } catch (final Exception e){
            model.addObject("error", e.getMessage());
            model.addObject("notSent", true);
        }

        return model;
    }

    @GetMapping("/reset-password")
    public ModelAndView showResetPasswordForm(@Param(value = "token") String token, ModelAndView model) {
        if (token != null) {
            Optional<User> user = userService.findByResetPasswordToken(token);
            model.addObject("token", token);

            if (user.isEmpty())
                model.addObject("tokenError", "Invalid Token");
        } else
            model.addObject("tokenError", "Invalid Token");

        model.setViewName("password/reset-password");
        return model;
    }

    @PostMapping("/reset-password")
    public ModelAndView processResetPassword(ModelAndView model, HttpServletRequest request) {
        String token = request.getParameter("token");
        String password = request.getParameter("password");
        model.setViewName("password/reset-password");

        boolean success = false;
        try {
            Optional<User> user = userService.findByResetPasswordToken(token);
            if (user.isEmpty())
                throw new Exception("Invalid Token");

            userService.updatePassword(user.get(), password);
            User currentUser = Utils.getCurrentUser();
            if (currentUser != null && currentUser.getId() != null)
                request.getSession().invalidate();

            success = true;
        } catch (final Exception e) {
            model.addObject("error", e.getMessage());
        }

        model.addObject("success", success);
        return model;
    }
}
