package com.example.banque.dto;

public class LoginResponse {
    private String token;
    private Long id;
    private String email;
    private String role;
    private Long accountId;

    public LoginResponse(String token, Long id, String email, String role, Long accountId) {
        this.token = token;
        this.id = id;
        this.email = email;
        this.role = role;
        this.accountId = accountId;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }
}
