package com.scm.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.scm.entities.User;
import com.scm.forms.UserForm;
import com.scm.helpers.Message;
import com.scm.helpers.MessageType;
import com.scm.services.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.scm.services.EmailService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.beans.factory.annotation.Value;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class PageController {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Value("${spring.mail.username}")
    private String supportEmail;

    @GetMapping("/")
    public String index() {
        return "redirect:/home";
    }

    @RequestMapping("/home")
    public String home(Model model) {
        System.out.println("Home page handler");
        // sending data to view
        model.addAttribute("name", "Substring Technologies");
        model.addAttribute("youtubeChannel", "Learn Code With Durgesh");
        model.addAttribute("githubRepo", "https://github.com/learncodewithdurgesh/");
        return "home";
    }

    // about route

    @RequestMapping("/about")
    public String aboutPage(Model model) {
        model.addAttribute("isLogin", true);
        System.out.println("About page loading");
        return "about";
    }

    // services

    @RequestMapping("/services")
    public String servicesPage() {
        System.out.println("services page loading");
        return "services";
    }

    // contact page

    @GetMapping("/contact")
    public String contact() {
        return new String("contact");
    }

    // Handle public contact form submit
    @PostMapping("/contact")
    public String submitContact(@RequestParam("name") String name,
                                @RequestParam("email") String email,
                                @RequestParam("subject") String subject,
                                @RequestParam("message") String message,
                                HttpSession session) {
        try {
            String body = "From: " + name + " <" + email + ">\n\n" + message;
            emailService.sendEmail(supportEmail, subject, body);
            session.setAttribute("message", com.scm.helpers.Message.builder()
                    .content("Thanks! Your message has been sent.")
                    .type(com.scm.helpers.MessageType.green)
                    .build());
        } catch (Exception ex) {
            session.setAttribute("message", com.scm.helpers.Message.builder()
                    .content("Failed to send message. Please try again later.")
                    .type(com.scm.helpers.MessageType.red)
                    .build());
        }
        return "redirect:/contact";
    }

    // feedback page
    @GetMapping("/feedback")
    public String feedback(Model model) {
        return "feedback";
    }

    // this is showing login page
    @GetMapping("/login")
    public String login() {
        return new String("login");
    }

    // registration page
    @GetMapping("/register")
    public String register(Model model) {

        UserForm userForm = new UserForm();
        // default data bhi daal sakte hai
        // userForm.setName("Durgesh");
        // userForm.setAbout("This is about : Write something about yourself");
        model.addAttribute("userForm", userForm);

        return "register";
    }

    // processing register

    @RequestMapping(value = "/do-register", method = RequestMethod.POST)
    public String processRegister(@Valid @ModelAttribute UserForm userForm, BindingResult rBindingResult,
            HttpSession session) {
        System.out.println("Processing registration");
        // fetch form data
        // UserForm
        System.out.println(userForm);

        // validate form data
        if (rBindingResult.hasErrors()) {
            return "register";
        }

        try {
            User user = new User();
            user.setName(userForm.getName());
            user.setEmail(userForm.getEmail());
            user.setPassword(passwordEncoder.encode(userForm.getPassword()));
            user.setAbout(userForm.getAbout());
            user.setPhoneNumber(userForm.getPhoneNumber());
            user.setEnabled(false);
            user.setProfilePic(null);

            User savedUser = userService.saveUser(user);
            System.out.println("user saved : " + savedUser.getEmail());

            Message message = Message.builder()
                    .content("Registration successful. Please login.")
                    .type(MessageType.green)
                    .build();
            session.setAttribute("message", message);
            return "redirect:/login";
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            // likely duplicate email or constraint violation
            Message message = Message.builder()
                    .content("Email already in use. Please try another email.")
                    .type(MessageType.red)
                    .build();
            session.setAttribute("message", message);
            return "redirect:/register";
        } catch (Exception ex) {
            Message message = Message.builder()
                    .content("Something went wrong during registration. Please try again.")
                    .type(MessageType.red)
                    .build();
            session.setAttribute("message", message);
            return "redirect:/register";
        }
    }

}
