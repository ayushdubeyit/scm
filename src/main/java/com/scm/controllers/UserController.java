package com.scm.controllers;


import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.scm.entities.User;
import com.scm.services.ImageService;
import com.scm.services.UserService;
import com.scm.services.EmailService;

@Controller
@RequestMapping("/user")
public class UserController {

    private Logger logger = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;
    private final ImageService imageService;
    private final EmailService emailService;

    public UserController(UserService userService, ImageService imageService, EmailService emailService) {
        this.userService = userService;
        this.imageService = imageService;
        this.emailService = emailService;
    }

    // user dashboard page
    @RequestMapping(value = "/dashboard")
    public String userDashboard() {
        return "user/dashboard";
    }

    // user profile page
    @RequestMapping(value = "/profile")
    public String userProfile(Model model,
                              Authentication authentication,
                              HttpSession session) {
        String email;

        if (authentication.getPrincipal() instanceof org.springframework.security.oauth2.core.user.OAuth2User oauthUser) {
            email = oauthUser.getAttribute("email");
        } else {
            email = authentication.getName();
        }

        User user = userService.getUserByEmail(email);
        model.addAttribute("loggedInUser", user);

        String message = (String) session.getAttribute("message");
        if (message != null) {
            model.addAttribute("sessionMessage", message);
            session.removeAttribute("message");
        }

        return "user/profile";
    }

    // Handle profile picture upload
    @PostMapping("/upload-profile-pic")
    public String uploadProfilePicture(@RequestParam("profilePic") MultipartFile file,
                                     Authentication authentication,
                                     HttpSession session) {
        try {
            String email;
            if (authentication.getPrincipal() instanceof org.springframework.security.oauth2.core.user.OAuth2User oauthUser) {
                email = oauthUser.getAttribute("email");
            } else {
                email = authentication.getName();
            }

            User user = userService.getUserByEmail(email);
            
            // Validate file
            if (file.isEmpty()) {
                session.setAttribute("message", "Please select a file to upload");
                return "redirect:/user/profile";
            }

            // Check file type
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                session.setAttribute("message", "Please upload only image files");
                return "redirect:/user/profile";
            }

            // Check file size (max 5MB)
            if (file.getSize() > 5 * 1024 * 1024) {
                session.setAttribute("message", "File size should be less than 5MB");
                return "redirect:/user/profile";
            }

            // Delete old profile picture if exists
            if (user.getProfilePic() != null && !user.getProfilePic().isEmpty()) {
                imageService.deleteImage(user.getProfilePic());
            }

            // Upload new image
            String filename = imageService.uploadImage(file, "profile");
            user.setProfilePic(filename);
            userService.updateUser(user);

            session.setAttribute("message", "Profile picture updated successfully");
            
        } catch (Exception e) {
            logger.error("Error uploading profile picture", e);
            session.setAttribute("message", "Failed to upload profile picture: " + e.getMessage());
        }

        return "redirect:/user/profile";
    }

    // Handle feedback submission (from /feedback page)
    @PostMapping("/feedback")
    public String submitFeedback(@RequestParam("subject") String subject,
                                 @RequestParam("message") String message,
                                 Authentication authentication,
                                 HttpSession session) {
        try {
            String email;
            if (authentication != null && authentication.getPrincipal() instanceof org.springframework.security.oauth2.core.user.OAuth2User oauthUser) {
                email = oauthUser.getAttribute("email");
            } else if (authentication != null) {
                email = authentication.getName();
            } else {
                email = "anonymous@localhost";
            }

            String body = "Feedback from: " + email + "\n\n" + message;
            // Send to configured support email (using spring.mail.username as recipient)
            emailService.sendEmail("${spring.mail.username}", subject, body);
            session.setAttribute("message", "Thanks for your feedback! We have received it.");
        } catch (Exception ex) {
            logger.error("Failed to send feedback email", ex);
            session.setAttribute("message", "Failed to send feedback. Please try again later.");
        }
        return "redirect:/feedback";
    }
}
