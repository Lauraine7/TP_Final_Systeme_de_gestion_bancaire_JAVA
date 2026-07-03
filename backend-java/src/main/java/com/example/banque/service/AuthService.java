package com.example.banque.service;

import com.example.banque.dto.LoginRequest;
import com.example.banque.dto.LoginResponse;
import com.example.banque.dto.SignupRequest;
import com.example.banque.model.Account;
import com.example.banque.model.User;
import com.example.banque.repository.UserRepository;
import com.example.banque.security.JwtUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final AccountService accountService;
    private final JwtUtils jwtUtils;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserRepository userRepository, AccountService accountService, JwtUtils jwtUtils) {
        this.userRepository = userRepository;
        this.accountService = accountService;
        this.jwtUtils = jwtUtils;
    }

    @Transactional
    public User signup(SignupRequest request) {
        validateSignupRequest(request);

        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Cet email est déjà utilisé");
        }
        User user = new User(request.getEmail(), passwordEncoder.encode(request.getPassword()), "USER");
        user = userRepository.save(user);
        try {
            Account account = accountService.createAccount(request.getNom(), request.getPrenom(), request.getEmail(), request.getTypeCompte(), request.getCodeBanque(), user.getId());
            user.setAccount(account);
            return user;
        } catch (RuntimeException ex) {
            userRepository.delete(user);
            throw ex;
        }
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur non trouvé"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Mot de passe incorrect");
        }
        Long accountId = user.getAccount() != null ? user.getAccount().getId() : null;
        String token = jwtUtils.generateJwtToken(user.getId(), user.getEmail(), user.getRole(), accountId);
        return new LoginResponse(token, user.getId(), user.getEmail(), user.getRole(), accountId);
    }

    @Transactional
    public User createAdmin(SignupRequest request) {
        if (request.getEmail() == null || request.getPassword() == null) {
            throw new IllegalArgumentException("email et password sont requis pour créer un admin");
        }
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Cet email est déjà utilisé");
        }
        User admin = new User(request.getEmail(), passwordEncoder.encode(request.getPassword()), "ADMIN");
        admin = userRepository.save(admin);
        Account account = accountService.createAccount(request.getNom() != null ? request.getNom() : "Admin",
                request.getPrenom() != null ? request.getPrenom() : "Admin",
                request.getEmail(), "service", "CENTRAL", admin.getId());
        admin.setAccount(account);
        return admin;
    }

    @Transactional
    public void bootstrapSuperadmin() {
        String superEmail = "super@gmail.com";
        userRepository.findByEmail(superEmail).ifPresent(user -> {
            // nothing to do if already present
        });
        if (userRepository.findByEmail(superEmail).isEmpty()) {
            User superadmin = new User(superEmail, passwordEncoder.encode("super123"), "SUPERADMIN");
            superadmin = userRepository.save(superadmin);
            Account account = accountService.createAccount("SUPER", "ADMIN", superEmail, "service", "CENTRAL", superadmin.getId());
            superadmin.setAccount(account);
        }
    }

    private void validateSignupRequest(SignupRequest request) {
        if (request.getEmail() == null || request.getPassword() == null || request.getNom() == null || request.getPrenom() == null) {
            throw new IllegalArgumentException("email, password, nom et prenom sont obligatoires pour l'inscription");
        }
    }
}
