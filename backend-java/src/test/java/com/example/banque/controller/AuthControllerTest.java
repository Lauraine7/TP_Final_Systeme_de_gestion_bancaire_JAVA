package com.example.banque.controller;

import com.example.banque.dto.LoginRequest;
import com.example.banque.dto.LoginResponse;
import com.example.banque.dto.MessageResponse;
import com.example.banque.dto.SignupRequest;
import com.example.banque.model.User;
import com.example.banque.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController controller;

    @Test
    void signup_ShouldReturn201() {
        SignupRequest req = new SignupRequest();
        User user = new User("a@b.com", "encoded", "USER");
        when(authService.signup(any())).thenReturn(user);

        ResponseEntity<?> resp = controller.signup(req);

        assertEquals(HttpStatus.CREATED, resp.getStatusCode());
        assertEquals("Compte utilisateur créé avec succès", ((MessageResponse) resp.getBody()).getMessage());
    }

    @Test
    void login_ShouldReturn200() {
        LoginRequest req = new LoginRequest();
        when(authService.login(any())).thenReturn(new LoginResponse("tok", 1L, "a@b.com", "USER", 10L));

        ResponseEntity<LoginResponse> resp = controller.login(req);

        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("tok", resp.getBody().getToken());
        assertEquals("a@b.com", resp.getBody().getEmail());
    }

    @Test
    void adminSignup_ShouldReturn201() {
        SignupRequest req = new SignupRequest();
        when(authService.createAdmin(any())).thenReturn(new User("admin@b.com", "encoded", "ADMIN"));

        ResponseEntity<?> resp = controller.adminSignup(req);

        assertEquals(HttpStatus.CREATED, resp.getStatusCode());
        assertEquals("Administrateur créé avec succès", ((MessageResponse) resp.getBody()).getMessage());
    }
}
