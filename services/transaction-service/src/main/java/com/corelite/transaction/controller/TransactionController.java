package com.corelite.transaction.controller;

import com.corelite.transaction.model.Transaction;
import com.corelite.transaction.service.TransactionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/transfer")
    public ResponseEntity<Map<String, Object>> initiateTransfer(@RequestBody Map<String, Object> request) {
        UUID accountId = UUID.fromString((String) request.get("accountId"));
        UUID counterpartyAccountId = UUID.fromString((String) request.get("counterpartyAccountId"));
        BigDecimal amount = new BigDecimal(request.get("amount").toString());
        String receiverName = (String) request.get("receiverName");
        String category = (String) request.get("category");
        String description = (String) request.get("description");
        String clientRef = (String) request.get("clientRef");

        Transaction transaction = transactionService.initiateTransfer(
                accountId, counterpartyAccountId, amount, receiverName, category, description, clientRef);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", transaction.getId(),
                "refNumber", transaction.getRefNumber(),
                "status", transaction.getStatus(),
                "amount", transaction.getAmount()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getTransaction(@PathVariable UUID id) {
        Transaction transaction = transactionService.getTransaction(id);
        return ResponseEntity.ok(Map.of(
                "id", transaction.getId(),
                "accountId", transaction.getAccountId(),
                "refNumber", transaction.getRefNumber(),
                "type", transaction.getType(),
                "amount", transaction.getAmount(),
                "status", transaction.getStatus(),
                "createdAt", transaction.getCreatedAt().toString()
        ));
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<Map<String, Object>>> getTransactionsByAccount(@PathVariable UUID accountId) {
        List<Transaction> transactions = transactionService.getTransactionsByAccount(accountId);
        List<Map<String, Object>> body = transactions.stream()
                .map(t -> Map.<String, Object>of(
                        "id", t.getId(),
                        "refNumber", t.getRefNumber(),
                        "type", t.getAccountId().equals(accountId) ? "DEBIT" : "CREDIT",
                        "amount", t.getAmount(),
                        "status", t.getStatus(),
                        "createdAt", t.getCreatedAt().toString(),
                        "accountId", t.getAccountId(),
                        "counterpartyAccountId", t.getCounterpartyAccountId() != null ? t.getCounterpartyAccountId() : ""
                ))
                .toList();
        return ResponseEntity.ok(body);
    }
}