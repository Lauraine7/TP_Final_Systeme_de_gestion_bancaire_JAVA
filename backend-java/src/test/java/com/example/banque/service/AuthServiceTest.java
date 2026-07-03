package com.example.banque.service;

import com.example.banque.dto.LoginRequest;
import com.example.banque.dto.LoginResponse;
import com.example.banque.dto.SignupRequest;
import com.example.banque.model.User;
import com.example.banque.repository.UserRepository;
import com.example.banque.security.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private JwtUtils jwtUtils;

    @InjectMocks
    private AuthService authService;

    private BCryptPasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
    }

    @Test
    void signup_ShouldCreateUserAndAccount() {
        SignupRequest request = new SignupRequest();
        request.setEmail("test@example.com");
        request.setPassword("Password123");
        request.setNom("Jean");
        request.setPrenom("Dupont");
        request.setTypeCompte("courant");
        request.setCodeBanque("UBA");

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(accountService.createAccount(anyString(), anyString(), anyString(), anyString(), anyString(), anyLong())).thenReturn(null);

        User result = authService.signup(request);

        assertNotNull(result);
        assertEquals("test@example.com", result.getEmail());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void login_ShouldReturnJwtResponse() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("secret");

        User user = new User("user@example.com", passwordEncoder.encode("secret"), "USER");

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));
        when(jwtUtils.generateJwtToken(anyLong(), anyString(), anyString(), any())).thenReturn("token123");

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("token123", response.getToken());
        assertEquals(user.getEmail(), response.getEmail());
    }
}
