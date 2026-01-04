package hanu.fit.se2.controller;

import hanu.fit.se2.Service.UserService;
import hanu.fit.se2.model.User.User;
import hanu.fit.se2.exception.UserNotFoundException;

import hanu.fit.se2.repository.UserRepository;
import hanu.fit.se2.util.Utility;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.query.Param;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.*;
import net.bytebuddy.utility.RandomString;

import java.io.UnsupportedEncodingException;

@Controller
public class AuthController {

    @Autowired
    PasswordEncoder encoder;
    @Autowired
    UserService userService;
    @Autowired
    UserRepository userRepository;
    @Autowired
    JavaMailSender mailSender;

    @GetMapping("/sign-in")
    public String signInPage() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return "redirect:/book/list";
        }

        return "Auth/sign-in";
    }
    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "Auth/forgotPasswordForm";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(HttpServletRequest request, Model model) {
        String email = request.getParameter("email");
        String token = RandomString.make(30);

        try {
            userService.updateResetPasswordToken(token, email);
            String resetPasswordLink = Utility.getSiteURL(request) + "/reset-password?token=" + token;
            sendEmail(email, resetPasswordLink);
            model.addAttribute("message", "We have sent a reset password link to your email. Please check.");

        } catch (UserNotFoundException ex) {
            model.addAttribute("error", ex.getMessage());
        } catch (UnsupportedEncodingException | MessagingException e) {
            model.addAttribute("error", "Error while sending email");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return "Auth/forgotPasswordForm";
    }

    public void sendEmail(String recipientEmail, String link)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message);

        helper.setFrom("contact@gmail.com", "CHANGE PASSWORD");
        helper.setTo(recipientEmail);

        String subject = "Here's the link to reset your password";

        String content = "<p>Hello,</p>"
                + "<p>You have requested to reset your password.</p>"
                + "<p>Click the link below to change your password:</p>"
                + "<p><a href=\"" + link + "\">Change my password</a></p>"
                + "<br>"
                + "<p>Ignore this email if you do remember your password, "
                + "or you have not made the request.</p>";

        helper.setSubject(subject);

        helper.setText(content, true);

        mailSender.send(message);
    }

    @GetMapping("/reset-password")
    public String showResetPasswordForm(@Param(value = "token") String token, Model model) {
        User user = userService.getByResetPasswordToken(token);
        model.addAttribute("token", token);

        if (user == null) {
            model.addAttribute("message", "Invalid Token");
            return "Auth/resetPasswordForm";
        }

        return "Auth/resetPasswordForm";
    }

    @PostMapping("/reset-password")
    public String processResetPassword(@RequestParam("token") String token,
                                       @RequestParam("password") String password,
                                       @RequestParam("confirmPassword") String confirmPassword,
                                       Model model) {
        model.addAttribute("title", "Reset your password");

        if (!password.equals(confirmPassword)) {
            model.addAttribute("message", "Passwords do not match");
            return "Auth/resetPasswordForm";
        }
        if (!password.matches("^(?=.*\\d)(?=.*[A-Z]).{6,60}$")) {
            model.addAttribute("message", "Password must be 6-60 characters and contain at least 1 digit and 1 uppercase letter");
            return "Auth/resetPasswordForm";
        }
        User user = userService.getByResetPasswordToken(token);
        if (user == null) {
            model.addAttribute("message", "Invalid Token");
            return "Auth/forgotPasswordForm";
        }
        userService.updatePassword(user, password);
        model.addAttribute("message", "You have successfully changed your password.");
        return "message";
    }
}
