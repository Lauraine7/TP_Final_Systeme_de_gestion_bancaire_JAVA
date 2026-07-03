package com.example.banque.controller;

import com.example.banque.dto.LoginRequest;
import com.example.banque.dto.LoginResponse;
import com.example.banque.dto.MessageResponse;
import com.example.banque.dto.SignupRequest;
import com.example.banque.model.User;
import com.example.banque.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody SignupRequest request) {
        User user = authService.signup(request);
        return ResponseEntity.status(201).body(new MessageResponse("Compte utilisateur créé avec succès"));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/admin/signup")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> adminSignup(@RequestBody SignupRequest request) {
        User user = authService.createAdmin(request);
        return ResponseEntity.status(201).body(new MessageResponse("Administrateur créé avec succès"));
    }
}
