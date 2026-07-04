package com.example.banque.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleIllegalArgument_ShouldReturn400() {
        ResponseEntity<Map<String, String>> resp = handler.handleIllegalArgument(
                new IllegalArgumentException("Mauvais arg"));
        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        assertEquals("Mauvais arg", resp.getBody().get("erreur"));
    }

    @Test
    void handleSecurityException_ShouldReturn403() {
        ResponseEntity<Map<String, String>> resp = handler.handleSecurityException(
                new SecurityException("Accès interdit"));
        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
        assertEquals("Accès interdit", resp.getBody().get("erreur"));
    }

    @Test
    void handleException_ShouldReturn500() {
        ResponseEntity<Map<String, String>> resp = handler.handleException(
                new Exception("Erreur interne"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, resp.getStatusCode());
        assertEquals("Erreur interne", resp.getBody().get("erreur"));
    }
}
