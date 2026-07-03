package com.example.banque.security;

import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import org.springframework.security.core.GrantedAuthority;

public class JwtUserDetails implements UserDetails {
    private final Long id;
    private final String email;
    private final String role;
    private final Long accountId;

    public JwtUserDetails(Long id, String email, String role, Long accountId) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.accountId = accountId;
    }

    public Long getId() {
        return id;
    }

    public Long getAccountId() {
        return accountId;
    }

    public String getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return java.util.Collections.emptyList();
    }

    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
