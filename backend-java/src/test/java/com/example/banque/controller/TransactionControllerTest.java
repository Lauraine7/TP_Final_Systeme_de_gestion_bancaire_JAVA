package com.example.banque.controller;

import com.example.banque.dto.AmountRequest;
import com.example.banque.dto.TransferRequest;
import com.example.banque.model.Transaction;
import com.example.banque.security.JwtUserDetails;
import com.example.banque.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionControllerTest {

    @Mock
    private TransactionService transactionService;

    @InjectMocks
    private TransactionController controller;

    private final JwtUserDetails user = new JwtUserDetails(1L, "user@test.com", "USER", 10L);
    private final JwtUserDetails admin = new JwtUserDetails(2L, "admin@test.com", "ADMIN", null);
    private final JwtUserDetails otherUser = new JwtUserDetails(3L, "other@test.com", "USER", 99L);

    private AmountRequest amount(Double v) {
        AmountRequest r = new AmountRequest();
        r.setMontant(v);
        return r;
    }

    @Test
    void deposit_ShouldReturn200() {
        Transaction tx = new Transaction("depot", 500.0, 0.0, 1500.0);
        tx.setId(1L);
        when(transactionService.deposit(10L, 500.0)).thenReturn(tx);

        ResponseEntity<?> resp = controller.deposit(10L, amount(500.0), user);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals("Dépôt effectué avec succès !", body.get("message"));
        assertEquals("depot", ((Transaction) body.get("transaction")).getType());
    }

    @Test
    void deposit_NotOwner_ShouldThrow() {
        assertThrows(SecurityException.class,
                () -> controller.deposit(10L, amount(100.0), otherUser));
    }

    @Test
    void withdraw_ShouldReturn200() {
        Transaction tx = new Transaction("retrait", 200.0, 10.0, 790.0);
        tx.setId(2L);
        when(transactionService.withdraw(10L, 200.0)).thenReturn(tx);

        ResponseEntity<?> resp = controller.withdraw(10L, amount(200.0), user);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals("Retrait effectué avec succès !", body.get("message"));
        assertEquals(10.0, body.get("frais"));
    }

    @Test
    void transfer_AsOwner_ShouldReturn200() {
        Transaction tx = new Transaction("transfer", 300.0, 0.0, 700.0);
        tx.setId(3L);
        when(transactionService.transfer(10L, 20L, 300.0)).thenReturn(tx);

        TransferRequest req = new TransferRequest();
        req.setExpediteurId(10L);
        req.setDestinataireId(20L);
        req.setMontant(300.0);

        ResponseEntity<?> resp = controller.transfer(req, user);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals("Transfert effectué avec succès", body.get("message"));
    }

    @Test
    void transfer_NotOwner_ShouldReturn403() {
        TransferRequest req = new TransferRequest();
        req.setExpediteurId(10L);
        req.setDestinataireId(20L);
        req.setMontant(300.0);

        ResponseEntity<?> resp = controller.transfer(req, otherUser);
        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
    }

    @Test
    void transfer_AsAdmin_ShouldReturn200() {
        Transaction tx = new Transaction("transfer", 500.0, 0.0, 0.0);
        tx.setId(4L);
        when(transactionService.transfer(10L, 20L, 500.0)).thenReturn(tx);

        TransferRequest req = new TransferRequest();
        req.setExpediteurId(10L);
        req.setDestinataireId(20L);
        req.setMontant(500.0);

        ResponseEntity<?> resp = controller.transfer(req, admin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }

    @Test
    void getTransactions_ShouldReturn200() {
        List<Transaction> txs = List.of(new Transaction(), new Transaction());
        when(transactionService.getTransactions(10L)).thenReturn(txs);

        ResponseEntity<?> resp = controller.getTransactions(10L, user);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals(2, body.get("total"));
    }

    @Test
    void getTransactions_NotOwner_ShouldThrow() {
        assertThrows(SecurityException.class,
                () -> controller.getTransactions(10L, otherUser));
    }

    @Test
    void assertOwnerOrAdmin_WithNullUser_ShouldThrow() {
        assertThrows(SecurityException.class,
                () -> controller.deposit(10L, amount(50.0), null));
    }

    @Test
    void assertOwnerOrAdmin_WithNullAccountId_ShouldThrow() {
        JwtUserDetails noAccUser = new JwtUserDetails(5L, "noacc@test.com", "USER", null);
        assertThrows(SecurityException.class,
                () -> controller.deposit(10L, amount(50.0), noAccUser));
    }

    @Test
    void withdraw_WithNullUser_ShouldThrow() {
        assertThrows(SecurityException.class,
                () -> controller.withdraw(10L, amount(50.0), null));
    }

    @Test
    void withdraw_WithNullAccountId_ShouldThrow() {
        JwtUserDetails noAccUser = new JwtUserDetails(6L, "noacc2@test.com", "USER", null);
        assertThrows(SecurityException.class,
                () -> controller.withdraw(10L, amount(50.0), noAccUser));
    }

    @Test
    void getTransactions_WithNullUser_ShouldThrow() {
        assertThrows(SecurityException.class,
                () -> controller.getTransactions(10L, null));
    }

    @Test
    void getTransactions_WithNullAccountId_ShouldThrow() {
        JwtUserDetails noAccUser = new JwtUserDetails(7L, "noacc3@test.com", "USER", null);
        assertThrows(SecurityException.class,
                () -> controller.getTransactions(10L, noAccUser));
    }

    @Test
    void transfer_WithNullUser_ShouldReturn403() {
        TransferRequest req = new TransferRequest();
        req.setExpediteurId(10L);
        req.setDestinataireId(20L);
        req.setMontant(100.0);

        ResponseEntity<?> resp = controller.transfer(req, null);
        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
    }

    @Test
    void deposit_AsAdmin_ShouldReturn200() {
        Transaction tx = new Transaction("depot", 500.0, 0.0, 1500.0);
        tx.setId(1L);
        when(transactionService.deposit(10L, 500.0)).thenReturn(tx);

        ResponseEntity<?> resp = controller.deposit(10L, amount(500.0), admin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }

    @Test
    void withdraw_AsAdmin_ShouldReturn200() {
        Transaction tx = new Transaction("retrait", 200.0, 10.0, 790.0);
        tx.setId(2L);
        when(transactionService.withdraw(10L, 200.0)).thenReturn(tx);

        ResponseEntity<?> resp = controller.withdraw(10L, amount(200.0), admin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
    }

    @Test
    void getTransactions_AsAdmin_ShouldReturn200() {
        List<Transaction> txs = List.of(new Transaction());
        when(transactionService.getTransactions(10L)).thenReturn(txs);

        ResponseEntity<?> resp = controller.getTransactions(10L, admin);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals(1, body.get("total"));
    }
}
