package com.scm.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.scm.repsitories.ContactRepo;
import com.scm.repsitories.UserRepo;

@RestController
@RequestMapping("/dev")
public class DevController {

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private ContactRepo contactRepo;

    @Value("${DEV_ADMIN_TOKEN:let-me-in}")
    private String adminToken;

    // WARNING: This endpoint deletes all users and contacts. Protect with token.
    @PostMapping("/clear-users")
    public ResponseEntity<String> clearUsers(@RequestParam("token") String token) {
        if (!adminToken.equals(token)) {
            return ResponseEntity.status(403).body("Forbidden: invalid token");
        }

        // Delete contacts first to avoid FK issues, then users
        contactRepo.deleteAll();
        userRepo.deleteAll();
        return ResponseEntity.ok("All users and contacts deleted.");
    }
}


