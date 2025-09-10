package com.scm.controllers;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.scm.entities.User;
import com.scm.helpers.Message;
import com.scm.helpers.MessageType;
import com.scm.repsitories.UserRepo;
import com.scm.services.EmailService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${server.baseUrl:http://localhost:8093}")
    private String baseUrl;

    // verify email
    @GetMapping("/verify-email")
    public String verifyEmail(
            @RequestParam("token") String token, HttpSession session) {

        User user = userRepo.findByEmailToken(token).orElse(null);

        if (user != null) {
            if (user.getEmailToken().equals(token)) {
                user.setEmailVerified(true);
                user.setEnabled(true);
                userRepo.save(user);
                session.setAttribute("message", Message.builder()
                        .type(MessageType.green)
                        .content("You email is verified. Now you can login")
                        .build());
                return "success_page";
            }

            session.setAttribute("message", Message.builder()
                    .type(MessageType.red)
                    .content("Email not verified! Token is invalid.")
                    .build());
            return "error_page";
        }

        session.setAttribute("message", Message.builder()
                .type(MessageType.red)
                .content("Email not verified! Token not found.")
                .build());

        return "error_page";
    }

    // Forgot password - request page
    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "forgot_password";
    }

    // Handle forgot password - send email with token link
    @PostMapping("/forgot-password")
    public String handleForgotPassword(@RequestParam("email") String email, HttpSession session) {
        var userOpt = userRepo.findByEmail(email);
        if (userOpt.isEmpty()) {
            session.setAttribute("message", Message.builder()
                    .type(MessageType.red)
                    .content("No account found with that email.")
                    .build());
            return "redirect:/auth/forgot-password";
        }

        User user = userOpt.get();
        String token = UUID.randomUUID().toString();
        user.setEmailToken(token);
        userRepo.save(user);

        String resetLink = baseUrl + "/auth/reset-password?token=" + token;
        String body = "Hi " + user.getName() + ",\n\nUse the link below to reset your password:\n" + resetLink +
                "\n\nIf you didn't request this, you can ignore this email.";
        try {
            emailService.sendEmail(user.getEmail(), "Reset your password", body);
        } catch (Exception ex) {
            // swallow any async dispatch issue to avoid blocking redirect
        }

        session.setAttribute("message", Message.builder()
                .type(MessageType.green)
                .content("Reset link sent to your email.")
                .build());
        return "redirect:/login";
    }

    // Reset password page
    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam("token") String token, HttpSession session) {
        var userOpt = userRepo.findByEmailToken(token);
        if (userOpt.isEmpty()) {
            session.setAttribute("message", Message.builder()
                    .type(MessageType.red)
                    .content("Invalid or expired reset link.")
                    .build());
            return "redirect:/login";
        }
        session.setAttribute("resetToken", token);
        return "reset_password";
    }

    // Handle reset password
    @PostMapping("/reset-password")
    public String handleResetPassword(@RequestParam("password") String password,
                                      @RequestParam("confirmPassword") String confirmPassword,
                                      HttpSession session) {
        Object tokenObj = session.getAttribute("resetToken");
        if (tokenObj == null) {
            session.setAttribute("message", Message.builder()
                    .type(MessageType.red)
                    .content("Reset session expired. Please request again.")
                    .build());
            return "redirect:/auth/forgot-password";
        }
        String token = tokenObj.toString();
        var userOpt = userRepo.findByEmailToken(token);
        if (userOpt.isEmpty()) {
            session.setAttribute("message", Message.builder()
                    .type(MessageType.red)
                    .content("Invalid reset token.")
                    .build());
            return "redirect:/auth/forgot-password";
        }

        if (password == null || password.isBlank() || !password.equals(confirmPassword)) {
            session.setAttribute("message", Message.builder()
                    .type(MessageType.red)
                    .content("Passwords do not match.")
                    .build());
            return "redirect:/auth/reset-password?token=" + token;
        }

        User user = userOpt.get();
        user.setPassword(passwordEncoder.encode(password));
        user.setEmailToken(null); // clear token
        userRepo.save(user);
        session.removeAttribute("resetToken");

        session.setAttribute("message", Message.builder()
                .type(MessageType.green)
                .content("Password updated. Please login.")
                .build());
        return "redirect:/login";
    }
}
