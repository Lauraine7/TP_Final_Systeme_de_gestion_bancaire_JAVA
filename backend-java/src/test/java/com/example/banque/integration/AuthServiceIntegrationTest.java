package com.example.banque.integration;

import com.example.banque.dto.LoginRequest;
import com.example.banque.dto.LoginResponse;
import com.example.banque.dto.SignupRequest;
import com.example.banque.model.User;
import com.example.banque.service.AuthService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthServiceIntegrationTest {

    @Autowired
    private AuthService authService;

    @Test
    @Order(1)
    @DisplayName("INT-AUTH-01: Inscription valide")
    void testSignup() {
        SignupRequest request = new SignupRequest();
        request.setEmail("newuser@test.com");
        request.setPassword("securePass123");
        request.setNom("Jean");
        request.setPrenom("Dupont");
        request.setTypeCompte("courant");
        request.setCodeBanque("UBA");

        User user = authService.signup(request);

        assertNotNull(user);
        assertEquals("newuser@test.com", user.getEmail());
        assertEquals("USER", user.getRole());
        assertNotNull(user.getAccount());
    }

    @Test
    @Order(2)
    @DisplayName("INT-AUTH-02: Login valide")
    void testLogin() {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("newuser@test.com");
        loginRequest.setPassword("securePass123");

        LoginResponse response = authService.login(loginRequest);

        assertNotNull(response.getToken());
        assertEquals("newuser@test.com", response.getEmail());
        assertEquals("USER", response.getRole());
    }

    @Test
    @Order(3)
    @DisplayName("INT-AUTH-03: Login email inexistant")
    void testLoginUnknownEmail() {
        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@test.com");
        request.setPassword("pass");

        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    }

    @Test
    @Order(4)
    @DisplayName("INT-AUTH-04: Login mauvais mot de passe")
    void testLoginWrongPassword() {
        LoginRequest request = new LoginRequest();
        request.setEmail("newuser@test.com");
        request.setPassword("wrongPassword");

        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    }

    @Test
    @Order(5)
    @DisplayName("INT-AUTH-05: Inscription email dupliqué")
    void testSignupDuplicateEmail() {
        SignupRequest request = new SignupRequest();
        request.setEmail("newuser@test.com");
        request.setPassword("anotherPass123");
        request.setNom("Pierre");
        request.setPrenom("Dupont");

        assertThrows(IllegalArgumentException.class, () -> authService.signup(request));
    }

    @Test
    @Order(6)
    @DisplayName("INT-AUTH-06: Inscription champs manquants")
    void testSignupMissingFields() {
        SignupRequest request = new SignupRequest();
        assertThrows(IllegalArgumentException.class, () -> authService.signup(request));
    }
}
