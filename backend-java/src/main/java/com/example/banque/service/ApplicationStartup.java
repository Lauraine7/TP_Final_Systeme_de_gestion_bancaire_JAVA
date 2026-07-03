package com.example.banque.service;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ApplicationStartup {
    private final AccountService accountService;
    private final AuthService authService;

    public ApplicationStartup(AccountService accountService, AuthService authService) {
        this.accountService = accountService;
        this.authService = authService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        accountService.ensureCentralBank();
        authService.bootstrapSuperadmin();
    }
}
