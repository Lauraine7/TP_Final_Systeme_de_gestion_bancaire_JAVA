package com.example.banque.service;

import com.example.banque.dto.LoginRequest;
import com.example.banque.dto.LoginResponse;
import com.example.banque.dto.SignupRequest;
import com.example.banque.model.Account;
import com.example.banque.model.User;
import com.example.banque.repository.UserRepository;
import com.example.banque.security.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

    // ── signup ─────────────────────────────────────────────────

    @Test
    void signup_ShouldThrowWhenMissingFields() {
        SignupRequest request = new SignupRequest();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> authService.signup(request));
        assertTrue(ex.getMessage().contains("obligatoires"));
    }

    @Test
    void signup_ShouldThrowWhenEmailMissing() {
        SignupRequest request = new SignupRequest();
        request.setPassword("pass");
        request.setNom("N");
        request.setPrenom("P");

        assertThrows(IllegalArgumentException.class, () -> authService.signup(request));
    }

    @Test
    void signup_ShouldThrowWhenPasswordMissing() {
        SignupRequest request = new SignupRequest();
        request.setEmail("a@b.com");
        request.setNom("N");
        request.setPrenom("P");

        assertThrows(IllegalArgumentException.class, () -> authService.signup(request));
    }

    @Test
    void signup_ShouldThrowWhenNomMissing() {
        SignupRequest request = new SignupRequest();
        request.setEmail("a@b.com");
        request.setPassword("pass");
        request.setPrenom("P");

        assertThrows(IllegalArgumentException.class, () -> authService.signup(request));
    }

    @Test
    void signup_ShouldThrowWhenPrenomMissing() {
        SignupRequest request = new SignupRequest();
        request.setEmail("a@b.com");
        request.setPassword("pass");
        request.setNom("N");

        assertThrows(IllegalArgumentException.class, () -> authService.signup(request));
    }

    @Test
    void signup_ShouldThrowWhenEmailAlreadyUsed() {
        SignupRequest request = new SignupRequest();
        request.setEmail("test@example.com");
        request.setPassword("Password123");
        request.setNom("Jean");
        request.setPrenom("Dupont");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(new User()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> authService.signup(request));
        assertTrue(ex.getMessage().contains("déjà utilisé"));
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
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(1L);
            return u;
        });
        Account mockAccount = new Account("Jean", "Dupont", "test@example.com", "courant", "UBA");
        mockAccount.setId(10L);
        when(accountService.createAccount(anyString(), anyString(), anyString(), anyString(), anyString(), anyLong()))
                .thenReturn(mockAccount);

        User result = authService.signup(request);

        assertNotNull(result);
        assertEquals("test@example.com", result.getEmail());
        assertEquals("USER", result.getRole());
        assertNotNull(result.getAccount());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void signup_ShouldRollbackUserWhenAccountFails() {
        SignupRequest request = new SignupRequest();
        request.setEmail("rollback@test.com");
        request.setPassword("Password123");
        request.setNom("Jean");
        request.setPrenom("Dupont");

        User savedUser = new User("rollback@test.com", "hashed", "USER");
        savedUser.setId(1L);

        when(userRepository.findByEmail("rollback@test.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(accountService.createAccount(eq("Jean"), eq("Dupont"), eq("rollback@test.com"), isNull(), isNull(), eq(1L)))
                .thenThrow(new IllegalArgumentException("Banque non supportée"));

        assertThrows(IllegalArgumentException.class, () -> authService.signup(request));

        verify(userRepository).delete(savedUser);
    }

    // ── login ──────────────────────────────────────────────────

    @Test
    void login_ShouldThrowWhenUserNotFound() {
        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@example.com");
        request.setPassword("pass");

        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> authService.login(request));
        assertTrue(ex.getMessage().contains("non trouvé"));
    }

    @Test
    void login_ShouldThrowWhenWrongPassword() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("wrongpass");

        User user = new User("user@example.com", passwordEncoder.encode("correctpass"), "USER");

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> authService.login(request));
        assertTrue(ex.getMessage().contains("incorrect"));
    }

    @Test
    void login_ShouldReturnJwtResponse() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("secret");

        User user = new User("user@example.com", passwordEncoder.encode("secret"), "USER");
        user.setId(1L);
        Account account = new Account();
        account.setId(10L);
        user.setAccount(account);

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));
        when(jwtUtils.generateJwtToken(anyLong(), anyString(), anyString(), any())).thenReturn("token123");

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("token123", response.getToken());
        assertEquals("user@example.com", response.getEmail());
        assertEquals("USER", response.getRole());
        assertEquals(10L, response.getAccountId());
    }

    @Test
    void login_ShouldHandleNullAccount() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("secret");

        User user = new User("user@example.com", passwordEncoder.encode("secret"), "USER");
        user.setId(1L);

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));
        when(jwtUtils.generateJwtToken(anyLong(), anyString(), anyString(), isNull())).thenReturn("token456");

        LoginResponse response = authService.login(request);

        assertNull(response.getAccountId());
    }

    // ── createAdmin ────────────────────────────────────────────

    @Test
    void createAdmin_ShouldThrowWhenMissingEmailOrPassword() {
        SignupRequest r1 = new SignupRequest(); r1.setPassword("pass");
        assertThrows(IllegalArgumentException.class, () -> authService.createAdmin(r1));

        SignupRequest r2 = new SignupRequest(); r2.setEmail("a@b.com");
        assertThrows(IllegalArgumentException.class, () -> authService.createAdmin(r2));
    }

    @Test
    void createAdmin_ShouldThrowWhenEmailExists() {
        SignupRequest request = new SignupRequest();
        request.setEmail("admin@test.com");
        request.setPassword("admin123");

        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(new User()));

        assertThrows(IllegalArgumentException.class, () -> authService.createAdmin(request));
    }

    @Test
    void createAdmin_ShouldCreateAdminWithProvidedNameAndPrenom() {
        SignupRequest request = new SignupRequest();
        request.setEmail("admin@test.com");
        request.setPassword("admin123");
        request.setNom("Super");
        request.setPrenom("User");

        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(2L);
            return u;
        });
        when(accountService.createAccount(eq("Super"), eq("User"), eq("admin@test.com"), eq("service"), eq("CENTRAL"), eq(2L)))
                .thenReturn(new Account());

        User result = authService.createAdmin(request);

        assertEquals("ADMIN", result.getRole());
    }

    @Test
    void createAdmin_ShouldCreateAdminWithDefaults() {
        SignupRequest request = new SignupRequest();
        request.setEmail("admin@test.com");
        request.setPassword("admin123");

        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(2L);
            return u;
        });
        when(accountService.createAccount(eq("Admin"), eq("Admin"), eq("admin@test.com"), eq("service"), eq("CENTRAL"), eq(2L)))
                .thenReturn(new Account());

        User result = authService.createAdmin(request);

        assertEquals("ADMIN", result.getRole());
    }

    // ── bootstrapSuperadmin ────────────────────────────────────

    @Test
    void bootstrapSuperadmin_ShouldDoNothingWhenPresent() {
        when(userRepository.findByEmail("super@gmail.com")).thenReturn(Optional.of(new User()));

        authService.bootstrapSuperadmin();

        verify(accountService, never()).createAccount(any(), any(), any(), any(), any(), any());
    }

    @Test
    void bootstrapSuperadmin_ShouldCreateWhenAbsent() {
        when(userRepository.findByEmail("super@gmail.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(99L);
            return u;
        });
        when(accountService.createAccount(eq("SUPER"), eq("ADMIN"), eq("super@gmail.com"), eq("service"), eq("CENTRAL"), eq(99L)))
                .thenReturn(new Account());

        authService.bootstrapSuperadmin();

        verify(userRepository).save(any(User.class));
        verify(accountService).createAccount(any(), any(), any(), any(), any(), anyLong());
    }
}
