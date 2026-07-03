package com.example.banque.service;

import com.example.banque.model.Account;
import com.example.banque.model.User;
import com.example.banque.repository.AccountRepository;
import com.example.banque.repository.TransactionRepository;
import com.example.banque.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {
    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AccountService accountService;

    @Test
    void createAccount_ShouldThrowWhenBankUnsupported() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Jean", "Dupont", "jean@example.com", "courant", "ABC", null));
        assertTrue(exception.getMessage().contains("Banque non supportée"));
    }

    @Test
    void createAccount_ShouldSaveAccountWhenValid() {
        when(accountRepository.findByEmail("jean@example.com")).thenReturn(Optional.empty());
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account result = accountService.createAccount("Jean", "Dupont", "jean@example.com", "courant", "UBA", null);

        assertNotNull(result);
        assertEquals("jean@example.com", result.getEmail());
        assertEquals("UBA", result.getCodeBanque());
        assertEquals("courant", result.getTypeCompte());
    }
}
